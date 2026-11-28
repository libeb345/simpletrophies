package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import quaternary.simpletrophies.client.TrophyFx;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffectType;
import quaternary.simpletrophies.common.etc.TrophyEffectType.GlowLayer;
import quaternary.simpletrophies.common.etc.TrophyEffectType.GlowShape;
import quaternary.simpletrophies.common.etc.TrophyEffectType.ParticleLayer;

/**
 * Interprets {@code data/<pack>/trophy_effect/<name>.json}: the same emitter and
 * geometry primitives the compiled effects use, but driven entirely by the data
 * pack file. Ids with no compiled renderer land here.
 */
public final class DataDrivenEffect implements TrophyFxRenderer {

    @Override
    public void emit(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick, float focus) {
        TrophyEffectType type = lookup(spec.id());
        if (type == null) {
            return;
        }
        for (ParticleLayer layer : type.particles()) {
            emitLayer(level, pos, data, spec, tick, focus, layer);
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
            TrophyData data, FxSpec spec, float time, float focus, int packedLight) {
        TrophyEffectType type = lookup(spec.id());
        if (type == null || type.glow().isEmpty()) {
            return;
        }
        VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());
        for (GlowLayer layer : type.glow()) {
            renderLayer(pose, vertex, spec, data, layer, time, focus);
        }
    }

    private static TrophyEffectType lookup(ResourceLocation id) {
        return TrophyEffectType.get(id).orElse(null);
    }

    private static void emitLayer(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick,
            float focus, ParticleLayer layer) {
        if (tick % layer.interval() != 0) {
            return;
        }
        int rgb = spec.color(colour(layer.color(), data.color()));
        Vector3f dust = TrophyFx.color(rgb);
        String particleId = layer.particle().toString();
        SimpleParticleType particle = particleId.equals("dust") || particleId.equals("simple_trophies:dust")
                ? null : TrophyFx.particle(particleId, null);
        float speed = layer.speed();
        float radius = layer.radius() * (1.0F + focus * 0.08F);
        for (int i = 0; i < layer.count(); i++) {
            float phase = i / (float) layer.count();
            double x;
            double y;
            double z;
            double drift;
            switch (layer.shape()) {
                case SPIRAL -> {
                    float angle = tick * 0.09F * speed + phase * Mth.TWO_PI;
                    x = pos.getX() + 0.5 + Mth.cos(angle) * radius;
                    y = pos.getY() + 0.30 + ((tick * 0.012F * speed + phase) % 1.0F) * layer.height();
                    z = pos.getZ() + 0.5 + Mth.sin(angle) * radius;
                    drift = 0.012;
                }
                case RING -> {
                    float angle = tick * 0.55F * speed + phase * Mth.TWO_PI;
                    x = pos.getX() + 0.5 + Mth.cos(angle) * radius;
                    y = pos.getY() + layer.height();
                    z = pos.getZ() + 0.5 + Mth.sin(angle) * radius;
                    drift = 0.0;
                }
                case COLUMN -> {
                    float angle = phase * Mth.TWO_PI;
                    x = pos.getX() + 0.5 + Mth.cos(angle) * radius * 0.35;
                    y = pos.getY() + 0.35 + ((tick * 0.02F * speed + phase) % 1.0F) * layer.height();
                    z = pos.getZ() + 0.5 + Mth.sin(angle) * radius * 0.35;
                    drift = 0.02;
                }
                default -> {
                    x = pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * radius * 2.0;
                    y = pos.getY() + 0.30 + level.random.nextDouble() * Math.max(0.1F, layer.height());
                    z = pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * radius * 2.0;
                    drift = 0.005;
                }
            }
            if (particle == null) {
                level.addParticle(new DustParticleOptions(dust, layer.size()), x, y, z, 0.0, drift, 0.0);
            } else {
                level.addParticle(particle, x, y, z, 0.0, drift, 0.0);
            }
        }
    }

    private static void renderLayer(PoseStack pose, VertexConsumer vertex, FxSpec spec, TrophyData data,
            GlowLayer layer, float time, float focus) {
        int rgb = spec.color(colour(layer.color(), data.color()));
        float alpha = Math.min(1.0F, layer.alpha() * (1.0F + focus * 0.7F));
        float spin = time * layer.spin();
        if (layer.shape() == GlowShape.COLUMN) {
            pose.pushPose();
            pose.translate(0.5F, layer.y() + layer.height() * 0.5F, 0.5F);
            FxGeometry.column(pose.last().pose(), vertex, layer.radius(), layer.height() * 0.5F, rgb, alpha);
            pose.popPose();
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, layer.y(), 0.5F);
        if (layer.billboard()) {
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(spin));
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(spin));
        }
        Matrix4f matrix = pose.last().pose();
        if (layer.shape() == GlowShape.DISC) {
            FxGeometry.disc(matrix, vertex, layer.radius(), rgb, alpha, layer.segments());
        } else {
            FxGeometry.ring(matrix, vertex, Math.max(0.0F, layer.radius() - layer.thickness()), 0.0F,
                    layer.radius(), 1.0F, layer.radius() + layer.thickness(), 0.0F, rgb, alpha,
                    layer.segments(), layer.arcs());
        }
        pose.popPose();
    }

    private static int colour(String value, int fallback) {
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        String hex = value.startsWith("#") ? value.substring(1) : value;
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException notAColour) {
            return fallback;
        }
    }
}
