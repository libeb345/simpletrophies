package quaternary.simpletrophies.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.etc.DateHelpers;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyHelpers;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/**
 * Placed trophy: the base itself is drawn by the chunk renderer (see
 * {@code BlockSimpleTrophy}), so this renderer only draws what has to move —
 * the displayed item, bobbing on a 25-tick sine and spinning at 2.5°/tick, and
 * a camera-facing label while the crosshair is on the trophy.
 */
public class RenderTileSimpleTrophy implements BlockEntityRenderer<TileSimpleTrophy> {

    public RenderTileSimpleTrophy(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRender(TileSimpleTrophy trophy, Vec3 cameraPos) {
        // 30-odd trophies in one room used to tank the frame rate (upstream issue #5);
        // skip the whole special renderer once the trophy is far away.
        return trophy.getBlockPos().distToCenterSqr(cameraPos) < 48.0D * 48.0D;
    }

    @Override
    public void render(TileSimpleTrophy trophy, float partialTick, PoseStack pose, MultiBufferSource buffer,
            int light, int overlay) {
        Level level = trophy.getLevel();
        if (level == null) {
            return;
        }
        TrophyData data = trophy.data();
        float time = level.getGameTime() + partialTick;
        if (!SimpleTrophiesConfig.skipBlockItems() && !data.display().isEmpty()) {
            renderItemOnPedestal(data.display(), trophy.getBlockPos(), time, pose, buffer, level, light, overlay);
        }
        renderLabel(trophy, data, pose, buffer, light);

        if (buffer instanceof MultiBufferSource.BufferSource bufferSource) {
            bufferSource.endBatch();
        }
    }

    private static void renderItemOnPedestal(ItemStack stack, BlockPos pos, float time, PoseStack pose,
            MultiBufferSource buffer, Level level, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        float bob = Mth.sin((time + ((pos.getX() ^ pos.getZ()) * 30)) / 25.0F) / 7.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.6F + bob, 0.5F);
        BakedModel model = minecraft.getItemRenderer().getModel(stack, level, null, 0);
        if (!model.isGui3d()) {
            pose.translate(0.0F, 0.2F, 0.0F);
        }
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.5F % 360.0F));
        pose.scale(1.6F, 1.6F, 1.6F);
        minecraft.getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, pose, buffer,
                level, 0);
        pose.popPose();
    }

    private static void renderLabel(TileSimpleTrophy trophy, TrophyData data, PoseStack pose,
            MultiBufferSource buffer, int light) {
        Minecraft minecraft = Minecraft.getInstance();
        HitResult hit = minecraft.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(trophy.getBlockPos())) {
            return;
        }
        Font font = minecraft.font;
        pose.pushPose();
        pose.translate(0.5F, 1.3F, 0.5F);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.02F, -0.02F, 0.02F);
        Matrix4f matrix = pose.last().pose();

        if (!data.name().isEmpty()) {
            Component name = TrophyHelpers.displayName(data);
            font.drawInBatch(name.getVisualOrderText(), -font.width(name) / 2.0F, 0.0F, 0xFFFFFFFF, false,
                    matrix, buffer, Font.DisplayMode.SEE_THROUGH, 0x40000000, light);
        }
        if (SimpleTrophiesConfig.showEarnedAt() && data.earnedAt() != 0L) {
            Component earnedAt = Component.literal(DateHelpers.epochToString(data.earnedAt()));
            font.drawInBatch(earnedAt.getVisualOrderText(), -font.width(earnedAt) / 2.0F, -12.0F,
                    0xFFBFBFBF, false, matrix, buffer, Font.DisplayMode.SEE_THROUGH, 0x40000000, light);
        }
        pose.popPose();
    }
}
