package quaternary.simpletrophies.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffect;
import quaternary.simpletrophies.client.TrophyFx;
import quaternary.simpletrophies.client.fx.LabelFx;
import quaternary.simpletrophies.client.fx.RevealFx;
import quaternary.simpletrophies.client.fx.TrophyFxRegistry;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/**
 * Placed trophy: the base itself is drawn by the chunk renderer (see
 * {@code BlockSimpleTrophy}), so this renderer only draws what has to move —
 * the displayed item, bobbing on a 25-tick sine and spinning at 2.5°/tick, and
 * a camera-facing label that fades in while the crosshair is on the trophy (see
 * {@link LabelFx}).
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
        boolean hovered = TrophyFx.isTargeted(trophy.getBlockPos());
        if (level instanceof ClientLevel clientLevel) {
            TrophyFxRegistry.render(pose, buffer, clientLevel, trophy.getBlockPos(), data, time,
                    trophy.focus(), light);
            if (!data.effects().isEmpty()) {
                RevealFx.render(pose, buffer, clientLevel, trophy.getBlockPos(), data,
                        (time - trophy.placedAt()) / 20.0F);
            }
        }
        if (!SimpleTrophiesConfig.skipBlockItems() && !data.display().isEmpty()) {
            renderItemOnPedestal(data, trophy.getBlockPos(), time, hovered, pose, buffer,
                    level, light, overlay);
        }
        FxSpec label = data.effect(TrophyEffect.LABEL).orElse(null);
        if (hovered && !LabelFx.screenMode(label)) {
            LabelFx.renderWorld(pose, buffer, data, label, trophy.focus());
        }
    }

    private static void renderItemOnPedestal(TrophyData data, BlockPos pos, float time, boolean hovered,
            PoseStack pose, MultiBufferSource buffer, Level level, int light, int overlay) {
        ItemStack stack = data.display();
        Minecraft minecraft = Minecraft.getInstance();
        float bob = Mth.sin((time + ((pos.getX() ^ pos.getZ()) * 30)) / 25.0F) / 7.0F;
        float breathe = 1.0F + Mth.sin(time / 90.0F) * 0.02F;
        float focus = hovered ? 1.06F : 1.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.6F + bob, 0.5F);
        BakedModel model = minecraft.getItemRenderer().getModel(stack, level, null, 0);
        if (!model.isGui3d()) {
            pose.translate(0.0F, 0.2F, 0.0F);
        }
        // 缓慢摇摆 + 呼吸缩放，让它不像一块贴图在转
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time / 41.0F) * 4.0F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.cos(time / 67.0F) * 3.0F));
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.5F % 360.0F));
        pose.scale(1.6F * breathe * focus, 1.6F * breathe * focus, 1.6F * breathe * focus);
        ItemStack renderStack = stack;
        if (data.hasEffect(TrophyEffect.GLOW)) {
            renderStack = TrophyFx.glinted(stack);
        }
        minecraft.getItemRenderer().renderStatic(renderStack, ItemDisplayContext.GROUND, light, overlay, pose,
                buffer, level, 0);
        pose.popPose();
    }

}
