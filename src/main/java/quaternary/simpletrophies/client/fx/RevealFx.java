package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import quaternary.simpletrophies.common.etc.TrophyData;

/**
 * The one-shot animation played when a trophy with effects is placed: a ring
 * expands across the pedestal while a soft flash blooms above it. Everything is
 * derived from the block entity's placement stamp, so nothing has to be animated
 * or synced frame by frame.
 */
public final class RevealFx {

    /** Seconds the reveal lasts. */
    public static final float DURATION = 2.5F;

    private RevealFx() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
            TrophyData data, float ageSeconds) {
        if (ageSeconds < 0.0F || ageSeconds >= DURATION) {
            return;
        }
        float progress = ageSeconds / DURATION;
        float fade = (1.0F - progress) * (1.0F - progress);
        int rgb = data.color();
        VertexConsumer vertex = buffer.getBuffer(FxGeometry.additive());

        pose.pushPose();
        pose.translate(0.5F, 0.378F, 0.5F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        float radius = 0.25F + progress * 1.05F;
        FxGeometry.ring(pose.last().pose(), vertex, radius * 0.80F, 0.0F, radius * 0.93F, 1.0F, radius, 0.0F,
                rgb, 0.85F * fade, 48, 1);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.5F, 1.05F, 0.5F);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        FxGeometry.disc(pose.last().pose(), vertex, 0.95F * (1.0F - progress * 0.55F), rgb, 0.45F * fade, 32);
        pose.popPose();
    }
}
