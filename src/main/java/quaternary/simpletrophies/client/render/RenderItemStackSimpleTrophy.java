package quaternary.simpletrophies.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.block.BlockSimpleTrophy;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyHelpers;

/**
 * Trophy in inventory / in hand: same pedestal, tinted from the stack's payload,
 * with the displayed item spinning in place. Replaces the original mod's
 * {@code TileEntityItemStackRenderer}.
 */
public class RenderItemStackSimpleTrophy extends BlockEntityWithoutLevelRenderer {

    private static RenderItemStackSimpleTrophy instance;
    private static int depth;

    private RenderItemStackSimpleTrophy() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static RenderItemStackSimpleTrophy get() {
        if (instance == null) {
            instance = new RenderItemStackSimpleTrophy();
        }
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffer,
            int light, int overlay) {
        TrophyData data = TrophyHelpers.data(stack);
        Minecraft minecraft = Minecraft.getInstance();
        BlockRenderDispatcher dispatcher = minecraft.getBlockRenderer();

        if (!SimpleTrophiesConfig.skipItemBases()) {
            BlockState state = SimpleTrophies.TROPHY.get().defaultBlockState()
                    .setValue(BlockSimpleTrophy.VARIANT, data.variant());
            BakedModel model = dispatcher.getBlockModel(state);
            int color = data.color();
            dispatcher.getModelRenderer().renderModel(pose.last(), buffer.getBuffer(RenderType.cutoutMipped()),
                    state, model, ((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F, light, overlay);
        }

        if (SimpleTrophiesConfig.skipItemItems() || data.display().isEmpty() || depth > 0) {
            return;
        }
        depth++;
        try {
            float time = (float) (Util.getMillis() % 3_600_000L) / 50.0F;
            pose.pushPose();
            pose.translate(0.5F, 0.55F, 0.5F);
            BakedModel model = minecraft.getItemRenderer().getModel(data.display(), minecraft.level, null, 0);
            if (!model.isGui3d()) {
                pose.translate(0.0F, 0.1F, 0.0F);
            }
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.5F % 360.0F));
            pose.scale(2.0F, 2.0F, 2.0F);
            minecraft.getItemRenderer().renderStatic(data.display(), ItemDisplayContext.GROUND, light, overlay,
                    pose, buffer, minecraft.level, 0);
            pose.popPose();
        } finally {
            depth--;
        }
    }
}
