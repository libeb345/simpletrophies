package quaternary.simpletrophies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.client.fx.LabelFx;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyEffect;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/**
 * Draws the hover label on the HUD for trophies whose {@code label} effect asked for
 * {@code mode=hud}. The default world label is drawn by the trophy's block entity
 * renderer instead; see {@link LabelFx}.
 */
@Mod.EventBusSubscriber(modid = SimpleTrophies.MODID, value = Dist.CLIENT)
public final class ClientLabelRenderer {

    private ClientLabelRenderer() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos pos = ClientTrophyFx.hovered();
        if (pos == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        if (!(minecraft.level.getBlockEntity(pos) instanceof TileSimpleTrophy trophy)) {
            return;
        }
        FxSpec label = trophy.data().effect(TrophyEffect.LABEL).orElse(null);
        if (!LabelFx.screenMode(label)) {
            return;
        }
        LabelFx.render(event.getGuiGraphics(), trophy.data(), label, trophy.focus());
    }
}
