package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import quaternary.simpletrophies.client.TrophyFx;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffect;

/**
 * The built-in effects. Parameters every one of them understands:
 *
 * <ul>
 *   <li>{@code c=#RRGGBB} — effect colour, defaulting to the trophy's trim colour</li>
 *   <li>{@code n} — particle count per burst</li>
 *   <li>{@code r} — radius / size multiplier</li>
 *   <li>{@code s} — speed multiplier</li>
 *   <li>{@code t} — ticks between bursts (particles only)</li>
 *   <li>{@code a} — alpha or dust scale</li>
 *   <li>{@code y} — vertical offset, {@code h} — height</li>
 * </ul>
 *
 * <p>Everything also brightens as {@code focus} rises, which is what makes a
 * trophy respond while the crosshair is on it.
 */
public final class BuiltinFx {

    private BuiltinFx() {
    }

    public static void register() {
        TrophyFxRegistry.register(TrophyEffect.AURA, new Aura());
        TrophyFxRegistry.register(TrophyEffect.ORBIT, new Orbit());
        TrophyFxRegistry.register(TrophyEffect.BEAM, new Beam());
        TrophyFxRegistry.register(TrophyEffect.HALO, new Halo());
        TrophyFxRegistry.register(TrophyEffect.POOL, new Pool());
        // The label effect styles the hover name plate (LabelFx reads it straight
        // from the trophy data); registering nothing here would send every label
        // spec through the data pack lookup each tick for no reason.
        TrophyFxRegistry.register(TrophyEffect.LABEL, new TrophyFxRenderer() {
        });
    }

    /** Deterministic helix of coloured dust, so it reads as a spiral instead of noise. */
    private static final class Aura implements TrophyFxRenderer {
        @Override
        public void emit(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick, float focus) {
            if (tick % burstInterval(spec) != 0) {
                return;
            }
            Vector3f color = TrophyFx.color(spec.color(data.color()));
            float speed = spec.num("s", 1.0F);
            float radius = 0.42F * spec.num("r", 1.0F) * (1.0F + focus * 0.08F);
            float rise = spec.num("h", 0.75F);
            int count = Mth.clamp(Math.round(spec.num("n", 3.0F)) + Math.round(focus * 2.0F), 1, 16);
            float phase = tick * 0.09F * speed;
            for (int i = 0; i < count; i++) {
                float angle = phase + i * (Mth.TWO_PI / count);
                float height = 0.30F + ((tick * 0.012F * speed + i / (float) count) % 1.0F) * rise;
                level.addParticle(new DustParticleOptions(color, spec.num("a", 0.8F)),
                        pos.getX() + 0.5 + Mth.cos(angle) * radius,
                        pos.getY() + height,
                        pos.getZ() + 0.5 + Mth.sin(angle) * radius,
                        0.0, 0.012, 0.0);
            }
            TrophyFx.sparkle(level, pos, data, level.random);
        }
    }

    /** A fast ring of dust around the displayed item. */
    private static final class Orbit implements TrophyFxRenderer {
        @Override
        public void emit(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick, float focus) {
            if (tick % burstInterval(spec) != 0) {
                return;
            }
            Vector3f color = TrophyFx.color(spec.color(data.color()));
            float radius = 0.30F * spec.num("r", 1.0F) * (1.0F + focus * 0.1F);
            int count = Mth.clamp(Math.round(spec.num("n", 4.0F)), 1, 16);
            float start = tick * 0.55F * spec.num("s", 1.0F) * (1.0F + focus * 0.5F);
            float height = spec.num("y", 0.72F) + Mth.sin(tick / 30.0F) * 0.04F;
            for (int i = 0; i < count; i++) {
                float angle = start + i * (Mth.TWO_PI / count);
                level.addParticle(new DustParticleOptions(color, spec.num("a", 0.9F)),
                        pos.getX() + 0.5 + Mth.cos(angle) * radius,
                        pos.getY() + height,
                        pos.getZ() + 0.5 + Mth.sin(angle) * radius,
                        0.0, 0.0, 0.0);
            }
        }
    }

    /** A column of light: three nested glow ribbons that always face the camera. */
    private static final class Beam implements TrophyFxRenderer {
        @Override
        public void emit(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick, float focus) {
            if (tick % 4 != 0) {
                return;
            }
            level.addParticle(TrophyFx.particle(spec.str("particle", "minecraft:end_rod"), ParticleTypes.END_ROD),
                    pos.getX() + 0.5, pos.getY() + spec.num("y", 0.40F) + 0.25, pos.getZ() + 0.5,
                    0.0, 0.03, 0.0);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
                TrophyData data, FxSpec spec, float time, float focus, int packedLight) {
            int rgb = spec.color(data.color());
            float base = spec.num("y", 0.40F);
            float height = spec.num("h", 1.5F) * (1.0F + focus * 0.1F);
            float radius = 0.13F * spec.num("r", 1.0F);
            float alpha = Math.min(1.0F, spec.num("a", 0.55F) * (1.0F + focus * 0.7F));
            VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());

            pose.pushPose();
            pose.translate(0.5F, base + height * 0.5F, 0.5F);
            // World-fixed geometry: the shaft used to be billboarded, which made it
            // swing around with the camera instead of standing still in the world.
            Matrix4f matrix = pose.last().pose();
            float half = height * 0.5F;
            FxGeometry.column(matrix, vertex, radius, half, rgb, alpha);
            FxGeometry.column(matrix, vertex, radius * 2.3F, half, rgb, alpha * 0.45F);
            FxGeometry.column(matrix, vertex, radius * 4.2F, half, rgb, alpha * 0.16F);
            pose.popPose();
        }
    }

    /** Two additive rings: one lying on the pedestal, one facing the camera behind the item. */
    private static final class Halo implements TrophyFxRenderer {
        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
                TrophyData data, FxSpec spec, float time, float focus, int packedLight) {
            int rgb = spec.color(data.color());
            float alpha = Math.min(1.0F, spec.num("a", 0.55F) * (1.0F + focus * 0.7F));
            float radius = 0.55F * spec.num("r", 1.0F) * (1.0F + focus * 0.05F);
            float spin = time * spec.num("s", 1.0F) * (1.0F + focus * 0.6F);
            float height = spec.num("y", 0.42F);
            float pulse = 0.85F + Mth.sin(time / 26.0F) * 0.15F;
            VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());

            pose.pushPose();
            pose.translate(0.5F, height, 0.5F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(spin * 12.0F));
            Matrix4f matrix = pose.last().pose();
            FxGeometry.ring(matrix, vertex, 0.62F * radius, 0.0F, 0.82F * radius, 1.0F, radius, 0.0F,
                    rgb, alpha * pulse, 40, 1);
            FxGeometry.ring(matrix, vertex, 0.26F * radius, 0.0F, 0.40F * radius, 0.55F, 0.52F * radius, 0.0F,
                    rgb, alpha * 0.6F, 32, 1);
            pose.popPose();

            pose.pushPose();
            pose.translate(0.5F, height + 0.45F, 0.5F);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(-spin * 8.0F));
            FxGeometry.ring(pose.last().pose(), vertex, 0.72F * radius, 0.0F, 0.88F * radius, 1.0F, radius, 0.0F,
                    rgb, alpha * 0.45F, 36, 4);
            pose.popPose();
        }
    }

    /** A pulsing pool of light on the pedestal's top face, with a thin ring around it. */
    private static final class Pool implements TrophyFxRenderer {
        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
                TrophyData data, FxSpec spec, float time, float focus, int packedLight) {
            int rgb = spec.color(data.color());
            float pulse = 1.0F + Mth.sin(time / 34.0F) * 0.06F + focus * 0.04F;
            float radius = 0.5F * spec.num("r", 1.0F);
            float alpha = Math.min(1.0F, spec.num("a", 0.5F) * (1.0F + focus * 0.7F));
            VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());

            pose.pushPose();
            pose.translate(0.5F, spec.num("y", 0.378F), 0.5F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(time * 3.0F * spec.num("s", 1.0F)));
            Matrix4f matrix = pose.last().pose();
            FxGeometry.disc(matrix, vertex, radius * pulse, rgb, alpha * 0.7F, 36);
            FxGeometry.ring(matrix, vertex, 0.80F * radius * pulse, 0.0F, 0.90F * radius * pulse, 1.0F,
                    radius * pulse, 0.0F, rgb, alpha, 36, 4);
            pose.popPose();
        }
    }

    private static int burstInterval(FxSpec spec) {
        return Math.max(1, Math.round(spec.num("t", 2.0F)));
    }
}
