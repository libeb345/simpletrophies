package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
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

/**
 * The hover label: name, description and earned date for the trophy under the
 * crosshair.
 *
 * <p>By default it is drawn in the world, centred over the trophy and turned to face
 * the camera, the way the original 1.12.2 mod drew its plate inside the block entity
 * renderer. {@code label(mode=hud)} switches it to a plate pinned above the crosshair
 * on the HUD instead, for players who would rather not have anything floating in the
 * scene.
 *
 * <p>The {@code label} effect restyles it: {@code y} moves the plate up or down
 * ({@code mode=hud}: in twelfths of a row, world: in tenths of a block),
 * {@code scale} sizes it, {@code c} / {@code c2} and {@code dc} / {@code dc2} colour
 * the name and the description (a second colour fades across each line),
 * {@code rainbow} shimmers hue per character, {@code wave} bobs them, {@code glow}
 * lights a band behind the name (HUD only), {@code shadow} adds the vanilla drop
 * shadow and {@code bg} sets the plate colour ({@code #AARRGGBB}, or {@code 0} for
 * none).
 */
public final class LabelFx {

    private static final int DEFAULT_BG = 0x40000000;
    private static final int DEFAULT_DESC = 0xFFB8B8B8;
    /** Distance from the screen centre up to the name row, in GUI pixels. */
    private static final int CROSSHAIR_LIFT = 42;
    /** The {@code y} the HUD plate treats as "no offset". */
    private static final float SCREEN_Y = 1.8F;
    /** World glyph scale, the same one vanilla uses for entity name tags. */
    private static final float WORLD_SCALE = 0.02F;
    /** Line height in glyph pixels, shared by both layouts so they wrap the same. */
    private static final int ROW = 9;
    /** Width the description wraps at in the world label. */
    private static final int WORLD_WRAP = 120;
    /** Height above the trophy's floor that the world plate is centred on. */
    private static final double WORLD_LIFT = 1.45D;

    private LabelFx() {
    }


    /** True when the {@code label} effect asked for the screen plate instead of the world one. */
    public static boolean screenMode(FxSpec labelSpec) {
        String mode = labelSpec == null ? "" : labelSpec.str("mode", "");
        return mode.equalsIgnoreCase("hud") || mode.equalsIgnoreCase("screen") || mode.equalsIgnoreCase("gui");
    }

    /**
     * Draws the label over the trophy in the world. The pose is the block entity
     * renderer's, already at the block's origin, so the plate sits on the trophy and
     * shrinks with distance like the item on the pedestal does.
     */
    public static void renderWorld(PoseStack pose, MultiBufferSource buffer, TrophyData data, FxSpec labelSpec,
            float focus) {
        if (focus <= 0.01F) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        FxSpec spec = labelSpec != null ? labelSpec : FxSpec.of(TrophyEffect.LABEL);
        float fade = focus * focus * (3.0F - 2.0F * focus);
        boolean shadow = spec.bool("shadow", false);
        float wave = spec.num("wave", 0.0F) * 2.0F;
        float scale = WORLD_SCALE * Math.max(0.25F, spec.num("scale", 1.0F));

        String name = data.name().isEmpty() ? "" : TrophyHelpers.displayName(data).getString();
        List<FormattedCharSequence> description = data.description().isEmpty() ? List.of()
                : font.split(Component.translatable(data.description()), WORLD_WRAP);
        int rows = Math.min(description.size(), 4);
        Component date = SimpleTrophiesConfig.showEarnedAt() && data.earnedAt() != 0L
                ? Component.literal(DateHelpers.epochToString(data.earnedAt())) : null;
        int total = (date != null ? ROW : 0) + (name.isEmpty() ? 0 : ROW) + rows * ROW;
        if (total == 0) {
            return;
        }
        int plate = spec.str("bg", "").trim().equals("0") ? 0 : scaleAlpha(spec.argb("bg", DEFAULT_BG), fade);
        int descColor = faded(spec.argb("dc", DEFAULT_DESC), fade);

        pose.pushPose();
        pose.translate(0.5D, WORLD_LIFT + spec.num("y", 0.0F) * 0.1D, 0.5D);
        pose.mulPose(minecraft.gameRenderer.getMainCamera().rotation());
        pose.scale(-scale, -scale, scale);
        float y = -total / 2.0F;
        if (date != null) {
            fillPlate(pose, buffer, y, font.width(date.getString()), plate);
            drawWorldLine(font, pose, buffer, date, faded(0xFFBFBFBF, fade), shadow, y);
            y += ROW;
        }
        if (!name.isEmpty()) {
            fillPlate(pose, buffer, y, font.width(name) + 2 * (int) Math.ceil(Math.abs(wave)), plate);
            drawWorldName(font, pose, buffer, spec, name, data.color(), fade, wave, shadow, y);
            y += ROW;
        }
        for (int i = 0; i < rows; i++) {
            FormattedCharSequence line = description.get(i);
            fillPlate(pose, buffer, y, font.width(line), plate);
            drawWorldLine(font, pose, buffer, line, descColor, shadow, y);
            y += ROW;
        }
        pose.popPose();
    }

    /**
     * One row's plate, as a single quad. The font's own background is off for every
     * row because it pads each glyph box by a pixel: drawn glyph by glyph those
     * boxes overlap and the translucent colour stacks up into darker seams.
     */
    private static void fillPlate(PoseStack pose, MultiBufferSource buffer, float y, int width, int argb) {
        if (argb == 0) {
            return;
        }
        float x0 = -width / 2.0F - 1.0F;
        float x1 = width / 2.0F + 1.0F;
        float y0 = y - 1.0F;
        float y1 = y + ROW;
        Matrix4f matrix = pose.last().pose();
        VertexConsumer vertices = buffer.getBuffer(RenderType.debugQuads());
        vertices.vertex(matrix, x0, y1, 0.0F).color(argb).endVertex();
        vertices.vertex(matrix, x1, y1, 0.0F).color(argb).endVertex();
        vertices.vertex(matrix, x1, y0, 0.0F).color(argb).endVertex();
        vertices.vertex(matrix, x0, y0, 0.0F).color(argb).endVertex();
    }

    /** One centred line of world text; its plate is already down. */
    private static void drawWorldLine(Font font, PoseStack pose, MultiBufferSource buffer,
            FormattedCharSequence line, int argb, boolean shadow, float y) {
        font.drawInBatch(line, -font.width(line) / 2.0F, y, argb, shadow, pose.last().pose(), buffer,
                Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
    }

    private static void drawWorldLine(Font font, PoseStack pose, MultiBufferSource buffer, Component line,
            int argb, boolean shadow, float y) {
        font.drawInBatch(line, -font.width(line) / 2.0F, y, argb, shadow, pose.last().pose(), buffer,
                Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
    }

    /** The name row of the world plate: gradient, rainbow and wave, glyph by glyph. */
    private static void drawWorldName(Font font, PoseStack pose, MultiBufferSource buffer, FxSpec spec,
            String plain, int trim, float fade, float wave, boolean shadow, float y) {
        boolean rainbow = spec.bool("rainbow", false);
        boolean gradient = spec.params().containsKey("c") || spec.params().containsKey("c2");
        float speed = spec.num("s", 1.0F);
        int from = spec.color(trim);
        int to = spec.params().containsKey("c2") ? spec.argb("c2", 0xFFFFFFFF) & 0xFFFFFF : from;
        if (!rainbow && !gradient && wave == 0.0F) {
            font.drawInBatch(plain, -font.width(plain) / 2.0F, y, faded(from, fade), shadow, pose.last().pose(),
                    buffer, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            return;
        }
        int width = font.width(plain);
        float x = -width / 2.0F;
        for (int i = 0; i < plain.length(); i++) {
            String glyph = String.valueOf(plain.charAt(i));
            int glyphWidth = font.width(glyph);
            float t = width > 0 ? (x + width / 2.0F + glyphWidth / 2.0F) / width : 0.5F;
            int rgb = rainbow ? rainbowColor(speed, i) : lerpColor(from, to, t);
            int offset = (int) Math.round(wave == 0.0F ? 0.0F
                    : wave * Mth.sin(seconds() * 9.0F * speed + i * 0.55F));
            font.drawInBatch(glyph, x, y + offset, faded(rgb, fade), shadow, pose.last().pose(), buffer,
                    Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            x += glyphWidth;
        }
    }

    /** Draws the label as a plate above the crosshair, or nothing when faded out. */
    public static void render(GuiGraphics graphics, TrophyData data, FxSpec labelSpec, float focus) {
        if (focus <= 0.01F) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        FxSpec spec = labelSpec != null ? labelSpec : FxSpec.of(TrophyEffect.LABEL);
        float fade = focus * focus * (3.0F - 2.0F * focus);
        float scale = Math.max(0.25F, spec.num("scale", 1.0F));
        int lift = CROSSHAIR_LIFT + Math.round((spec.num("y", SCREEN_Y) - SCREEN_Y) * 12.0F);

        Component name = TrophyHelpers.displayName(data);
        boolean hasName = !data.name().isEmpty();
        List<FormattedCharSequence> description = data.description().isEmpty() ? List.of()
                : font.split(Component.translatable(data.description()), 180);
        int rows = Math.min(description.size(), 4);
        Component date = SimpleTrophiesConfig.showEarnedAt() && data.earnedAt() != 0L
                ? Component.literal(DateHelpers.epochToString(data.earnedAt())) : null;
        float wave = spec.num("wave", 0.0F) * 2.0F;

        int plate = spec.str("bg", "").trim().equals("0") ? 0 : scaleAlpha(spec.argb("bg", DEFAULT_BG), fade);

        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F - lift, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);

        if (plate != 0) {
            if (date != null) {
                int width = font.width(date.getString());
                graphics.fill(-width / 2 - 2, -20, width / 2 + 2, -9, plate);
            }
            if (hasName) {
                int width = font.width(name.getString());
                int pad = (int) Math.ceil(Math.abs(wave)) + 1;
                graphics.fill(-width / 2 - 2, -1 - pad, width / 2 + 2, 10 + pad, plate);
            }
            for (int i = 0; i < rows; i++) {
                int rowY = (hasName ? 11 : 1) + i * 10;
                int width = font.width(description.get(i));
                graphics.fill(-width / 2 - 2, rowY - 1, width / 2 + 2, rowY + 9, plate);
            }
        }

        if (date != null) {
            int width = font.width(date.getString());
            graphics.drawString(font, date, -width / 2, -19, faded(0xFFBFBFBF, fade), false);
        }
        if (hasName) {
            drawName(graphics, font, spec, name, fade, data.color(), wave);
        }
        for (int i = 0; i < rows; i++) {
            int rowY = (hasName ? 11 : 1) + i * 10;
            FormattedCharSequence line = description.get(i);
            int width = font.width(line);
            graphics.drawString(font, line, -width / 2, rowY, faded(spec.argb("dc", DEFAULT_DESC), fade), false);
        }
        graphics.pose().popPose();
    }

    /** The name row: an optional glow band behind it, then the glyphs. */
    private static void drawName(GuiGraphics graphics, Font font, FxSpec spec, Component name, float fade,
            int trim, float wave) {
        String plain = name.getString();
        if (plain.isEmpty()) {
            return;
        }
        boolean rainbow = spec.bool("rainbow", false);
        boolean gradient = spec.params().containsKey("c") || spec.params().containsKey("c2");
        boolean shadow = spec.bool("shadow", false);
        float speed = spec.num("s", 1.0F);
        int from = spec.color(trim);
        int to = spec.params().containsKey("c2") ? spec.argb("c2", 0xFFFFFFFF) & 0xFFFFFF : from;
        int width = font.width(plain);
        float glow = Math.min(1.0F, spec.num("glow", 0.0F)) * 0.5F;

        if (glow > 0.0F && fade > 0.05F) {
            float pulse = 0.85F + Mth.sin(seconds() * 3.125F) * 0.15F;
            int alpha = Math.round(Mth.clamp(glow * pulse * fade, 0.0F, 1.0F) * 140.0F);
            graphics.fill(-width / 2 - 4, -4, width / 2 + 4, 10, (alpha << 24) | lerpColor(from, to, 0.5F));
        }

        if (!rainbow && !gradient && wave == 0.0F) {
            graphics.drawString(font, name, -width / 2, 0, faded(from, fade), shadow);
            return;
        }

        int x = -width / 2;
        for (int i = 0; i < plain.length(); i++) {
            String glyph = String.valueOf(plain.charAt(i));
            int glyphWidth = font.width(glyph);
            float t = width > 0 ? (x + width / 2.0F + glyphWidth / 2.0F) / width : 0.5F;
            int rgb = rainbow ? rainbowColor(speed, i) : lerpColor(from, to, t);
            int offset = (int) Math.round(wave == 0.0F ? 0.0F
                    : wave * Mth.sin(seconds() * 9.0F * speed + i * 0.55F));
            graphics.drawString(font, glyph, x, offset, faded(rgb, fade), shadow);
            x += glyphWidth;
        }
    }

    /**
     * Seconds since an arbitrary origin, wrapped to a thousand so the float keeps
     * its fraction. Feeding raw epoch milliseconds through a division first loses
     * every bit past the second: at 8.9e8 a float step is 64, so one character's
     * offset from the next vanished and a whole rainbow came out one flat colour.
     */
    private static float seconds() {
        return (System.currentTimeMillis() % 1_000_000L) * 0.001F;
    }

    /** A quarter of the hue wheel per character, so even a two-letter name reads as a rainbow. */
    private static int rainbowColor(float speed, int index) {
        float hue = (seconds() * 0.5F * speed + index * 0.25F) % 1.0F;
        return Mth.hsvToRgb(hue, 0.7F, 1.0F);
    }

    private static int lerpColor(int from, int to, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int red = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int green = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int blue = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return (red << 16) | (green << 8) | blue;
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
