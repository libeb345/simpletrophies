package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.etc.DateHelpers;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffect;
import quaternary.simpletrophies.common.etc.TrophyHelpers;

import java.util.List;
import java.util.Locale;

/**
 * The hover label — name, description and earned date — and everything that can
 * be done to it. Two layers of behaviour:
 *
 * <ul>
 *   <li>Everyone gets the fixed-up plain look: the whole label is drawn after the
 *       rest of the frame with depth-tested text ({@link Font.DisplayMode#NORMAL}).
 *       That path is what keeps it sharp — with Modern UI installed it renders
 *       signed distance fields of the real typeface at high resolution, while the
 *       see-through mode falls back to 8px bitmap glyphs magnified into a blur.
 *       The name row hangs just above the displayed item, the description runs
 *       beneath it and the earned date floats above the name. The whole label
 *       fades in and out with the crosshair's focus value instead of popping.
 *       {@code mode=see} opts back into the old see-through look: it ignores
 *       depth so nothing can ever cover it, but renders blurry under Modern UI.</li>
 *   <li>The {@code label} effect ({@link TrophyEffect#LABEL}) restyles the text:
 *       a flat colour, a two-colour gradient, a rainbow shimmer, a per-character
 *       wave and an additive glow behind the name. Parameters:
 *       <ul>
 *         <li>{@code y} / {@code scale} — height of the name row above the block's
 *             base (1.8) and font scale (0.02)</li>
 *         <li>{@code c} / {@code c2} — name colour and gradient end ({@code c} alone tints, both fade across the line)</li>
 *         <li>{@code dc} / {@code dc2} — the same for the description, which otherwise stays plain</li>
 *         <li>{@code rainbow} — hue shimmer per character ({@code s} adjusts speed; beats the gradient)</li>
 *         <li>{@code wave} — per-character bob on the name; 1 is a gentle 2px wave</li>
 *         <li>{@code glow} — soft bloom behind the name (0-1)</li>
 *         <li>{@code shadow} — vanilla drop shadow on the name, off by default: at
 *             crisp glyph sizes the 0.5px offset just reads as a smudge</li>
 *         <li>{@code bg} — backing plate colour, {@code #RRGGBB} or {@code #AARRGGBB}, {@code 0} removes it</li>
 *         <li>{@code mode} — {@code normal} (default, sharp; depth-tested) or {@code see}
 *             (ignores depth so every angle works, blurry under Modern UI)</li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p>There is deliberately no outline: a ring of darker glyphs around text this
 * small fills the gaps between CJK strokes, so the line reads as black text
 * sitting on top of the colour. The parameters {@code outline} and {@code oc} are
 * accepted and ignored, so trophies made while they existed still parse.
 *
 * <p>The backing plates are all drawn and flushed before any glyph, so a plate can
 * never be left in a batch that ends up on top of the text and greys it out.
 */
public final class LabelFx {

    /** Default height: clears the bobbing, hover-zoomed item while hanging as low as possible. */
    private static final float DEFAULT_Y = 1.8F;
    private static final float DEFAULT_SCALE = 0.02F;
    private static final int DEFAULT_BG = 0x40000000;
    /** Description grey, deliberately a step darker than the white name so it reads as secondary. */
    private static final int DEFAULT_DESC = 0xFFB8B8B8;

    private LabelFx() {
    }

    public static void renderLabel(PoseStack pose, MultiBufferSource buffer, TrophyData data, FxSpec labelSpec,
            float time, float focus, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        // A bare label id means all defaults, which lets the rest of this class skip null checks.
        FxSpec spec = labelSpec != null ? labelSpec : FxSpec.of(TrophyEffect.LABEL);
        float fade = focus * focus * (3.0F - 2.0F * focus);
        float y = spec.num("y", DEFAULT_Y);
        float scale = spec.num("scale", DEFAULT_SCALE);
        // Depth-tested normal text by default: that is the path Modern UI renders as
        // signed distance fields, and see-through falls back to magnified 8px bitmap
        // glyphs — the blur this label used to ship with. mode=see trades the
        // sharpness back for the always-on-top, any-angle readability.
        Font.DisplayMode mode = spec.str("mode", "normal").toLowerCase(Locale.ROOT).startsWith("see")
                ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
        int bg = DEFAULT_BG;
        if (spec.params().containsKey("bg")) {
            // "0" removes the plate outright; #RRGGBB keeps the default 25% alpha, #AARRGGBB replaces it.
            bg = spec.str("bg", "").trim().equals("0") ? 0 : spec.argb("bg", DEFAULT_BG);
        }
        int plate = scaleAlpha(bg, fade);

        pose.pushPose();
        pose.translate(0.5F, y, 0.5F);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(scale, -scale, scale);
        Matrix4f matrix = pose.last().pose();

        boolean hasName = !data.name().isEmpty();
        List<FormattedCharSequence> description = data.description().isEmpty() ? List.of()
                : font.split(Component.translatable(data.description()), 180);
        int rows = Math.min(description.size(), 4);
        boolean showDate = SimpleTrophiesConfig.showEarnedAt() && data.earnedAt() != 0L;
        float wave = waveAmplitude(spec);
        float namePad = 1.0F + Math.abs(wave);

        // Pass one: every backing plate, flushed before any glyph.
        if (showDate) {
            float width = font.width(dateText(data));
            drawPlate(matrix, buffer, mode, -width / 2.0F - 1.0F, -11.0F, width / 2.0F + 1.0F, -1.0F,
                    plate, light);
        }
        if (rows > 0) {
            for (int i = 0; i < rows; i++) {
                float rowY = (hasName ? 10.0F : 0.0F) + i * 10.0F;
                float width = font.width(description.get(i));
                drawPlate(matrix, buffer, mode, -width / 2.0F - 1.0F, rowY - 1.0F,
                        width / 2.0F + 1.0F, rowY + 9.0F, plate, light);
            }
        }
        if (hasName) {
            float width = font.width(TrophyHelpers.displayName(data).getString());
            drawPlate(matrix, buffer, mode, -width / 2.0F - 1.0F, -1.0F - namePad,
                    width / 2.0F + 1.0F, 9.0F + namePad, plate, light);
        }
        flush(buffer, plateType(mode));

        // Pass two: the texts.
        if (showDate) {
            Component earnedAt = dateText(data);
            float width = font.width(earnedAt);
            font.drawInBatch(earnedAt.getVisualOrderText(), -width / 2.0F, -10.0F,
                    scaleAlpha(0xFFBFBFBF, fade), false, matrix, buffer, mode, 0, light);
        }
        if (rows > 0) {
            int from = spec.argb("dc", DEFAULT_DESC);
            boolean gradient = spec.params().containsKey("dc2");
            int to = gradient ? spec.argb("dc2", 0xFFFFFFFF) & 0xFFFFFF : from;
            for (int i = 0; i < rows; i++) {
                float rowY = (hasName ? 10.0F : 0.0F) + i * 10.0F;
                FormattedCharSequence line = description.get(i);
                if (gradient) {
                    String text = plain(line);
                    float width = font.width(text);
                    drawStyledLine(font, buffer, text, -width / 2.0F, rowY, matrix, mode, light, fade,
                            false, 1.0F, from, to, 0.0F, time, false);
                } else {
                    float width = font.width(line);
                    font.drawInBatch(line, -width / 2.0F, rowY, scaleAlpha(from, fade), false,
                            matrix, buffer, mode, 0, light);
                }
            }
        }
        if (hasName) {
            renderName(font, buffer, spec, TrophyHelpers.displayName(data), time, fade, matrix, mode,
                    light, data.color(), wave, spec.bool("shadow", false));
        }
        pose.popPose();
    }

    private static Component dateText(TrophyData data) {
        return Component.literal(DateHelpers.epochToString(data.earnedAt()));
    }

    /** The name row: glow behind, colour on top. */
    private static void renderName(Font font, MultiBufferSource buffer, FxSpec spec, Component name,
            float time, float fade, Matrix4f matrix, Font.DisplayMode mode, int light, int trim,
            float wave, boolean shadow) {
        String plain = name.getString();
        if (plain.isEmpty()) {
            return;
        }
        float width = font.width(plain);
        boolean rainbow = spec.bool("rainbow", false);
        boolean styled = rainbow || spec.params().containsKey("c") || spec.params().containsKey("c2")
                || wave > 0.0F;
        float speed = spec.num("s", 1.0F);
        int from = spec.color(trim);
        int to = spec.params().containsKey("c2") ? spec.argb("c2", 0xFFFFFFFF) & 0xFFFFFF : from;
        float glow = Math.min(1.0F, spec.num("glow", 0.0F)) * 0.5F;

        if (glow > 0.0F && fade > 0.05F) {
            float pulse = 0.85F + Mth.sin(time / 20.0F) * 0.15F;
            VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());
            FxGeometry.disc(matrix, vertex, width * 0.5F + 6.0F, lerpColor(from, to, 0.5F),
                    glow * pulse * fade, 28);
            // The glyphs must sit on top of the bloom, so flush the additive batch right here.
            flush(buffer, FxGeometry.additive());
        }

        if (styled) {
            drawStyledLine(font, buffer, plain, -width / 2.0F, 0.0F, matrix, mode, light, fade,
                    rainbow, speed, from, to, wave, time, shadow);
        } else {
            // No colour override: draw the styled sequence whole, so a trim-coloured
            // name keeps its tint exactly like it did before the label effect existed.
            font.drawInBatch(name.getVisualOrderText(), -width / 2.0F, 0.0F, faded(0xFFFFFF, fade), shadow,
                    matrix, buffer, mode, 0, light);
        }
    }

    /**
     * One line of styled text. The per-character colour rides on the character
     * styles, so the whole line still reaches the font renderer as a single call —
     * no doubled glyph edges, and a font-rendering mod like ModernUI sees exactly
     * the call shape it renders crisply.
     *
     * <p>A {@code wave} needs real per-character offsets, so that case is drawn
     * character by character; everything else stays one whole-line call.
     */
    private static void drawStyledLine(Font font, MultiBufferSource buffer, String line, float x0, float y,
            Matrix4f matrix, Font.DisplayMode mode, int light, float fade, boolean rainbow,
            float speed, int from, int to, float wave, float time, boolean shadow) {
        float width = font.width(line);
        if (wave == 0.0F) {
            FormattedCharSequence sequence = visitor -> {
                int index = 0;
                float x = 0.0F;
                for (int i = 0; i < line.length(); ) {
                    int codePoint = line.codePointAt(i);
                    int charWidth = font.width(Character.toString(codePoint));
                    Style style = Style.EMPTY;
                    if (rainbow || from != to) {
                        float t = width > 0.0F ? (x + charWidth * 0.5F) / width : 0.5F;
                        style = style.withColor(TextColor.fromRgb(rainbow
                                ? rainbowColor(time, speed, index) : lerpColor(from, to, t)));
                    }
                    if (!visitor.accept(index++, style, codePoint)) {
                        return false;
                    }
                    x += charWidth;
                    i += Character.charCount(codePoint);
                }
                return true;
            };
            font.drawInBatch(sequence, x0, y, faded(from, fade), shadow, matrix, buffer, mode, 0, light);
            return;
        }

        float[] offsets = waveOffsets(line, speed, time, wave);
        float x = x0;
        for (int i = 0; i < line.length(); i++) {
            String ch = String.valueOf(line.charAt(i));
            float charWidth = font.width(ch);
            float t = width > 0.0F ? (x + charWidth * 0.5F - x0) / width : 0.5F;
            int rgb = rainbow ? rainbowColor(time, speed, i) : lerpColor(from, to, t);
            font.drawInBatch(ch, x, y + offsets[i], faded(rgb, fade), shadow, matrix, buffer, mode, 0, light);
            x += charWidth;
        }
    }

    private static float[] waveOffsets(String line, float speed, float time, float wave) {
        float[] offsets = new float[line.length()];
        for (int i = 0; i < line.length(); i++) {
            offsets[i] = wave * Mth.sin(time * 0.09F * speed + i * 0.55F);
        }
        return offsets;
    }

    /**
     * The backing plate, as its own quad drawn ahead of the glyphs. Vanilla rides
     * the plate inside the text batch at the same depth, so it lands on top of the
     * glyph pixels and tints them by its alpha; drawing it first keeps the glyphs
     * full-strength. The z nudge keeps it just behind the glyph plane, and depth
     * follows the text's mode.
     */
    private static void drawPlate(Matrix4f matrix, MultiBufferSource buffer, Font.DisplayMode mode,
            float x0, float y0, float x1, float y1, int argb, int light) {
        if ((argb >>> 24) == 0) {
            return;
        }
        VertexConsumer vertex = buffer.getBuffer(plateType(mode));
        vertex.addVertex(matrix, x0, y1, -0.01F).setColor(argb).setLight(light);
        vertex.addVertex(matrix, x1, y1, -0.01F).setColor(argb).setLight(light);
        vertex.addVertex(matrix, x1, y0, -0.01F).setColor(argb).setLight(light);
        vertex.addVertex(matrix, x0, y0, -0.01F).setColor(argb).setLight(light);
    }

    private static RenderType plateType(Font.DisplayMode mode) {
        return mode == Font.DisplayMode.SEE_THROUGH
                ? RenderType.textBackgroundSeeThrough() : RenderType.textBackground();
    }

    /** Flushes one batch now, so later draws in this frame cannot land underneath it. */
    private static void flush(MultiBufferSource buffer, RenderType type) {
        if (buffer instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(type);
        }
    }

    private static int rainbowColor(float time, float speed, int index) {
        return Mth.hsvToRgb((time * 0.02F * speed + index * 0.07F) % 1.0F, 0.7F, 1.0F);
    }

    /** Flattens a formatted sequence into the plain text it draws. */
    private static String plain(FormattedCharSequence sequence) {
        StringBuilder out = new StringBuilder();
        sequence.accept((index, style, codePoint) -> {
            out.appendCodePoint(codePoint);
            return true;
        });
        return out.toString();
    }

    private static int lerpColor(int from, int to, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int red = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int green = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int blue = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return (red << 16) | (green << 8) | blue;
    }

    /** {@code wave} in units of "1 = a gentle 2px bob", so the bare flag reads as on. */
    private static float waveAmplitude(FxSpec spec) {
        return spec.num("wave", 0.0F) * 2.0F;
    }

    /** RGB in, ARGB out: the colour at {@code fade} opacity. */
    private static int faded(int rgb, float fade) {
        return (Math.round(Mth.clamp(fade, 0.0F, 1.0F) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }

    /** ARGB in, ARGB out: keeps the RGB and multiplies the alpha channel by {@code fade}. */
    private static int scaleAlpha(int argb, float fade) {
        int alpha = Math.round(((argb >>> 24) & 0xFF) * Mth.clamp(fade, 0.0F, 1.0F));
        return (alpha << 24) | (argb & 0xFFFFFF);
    }
}
