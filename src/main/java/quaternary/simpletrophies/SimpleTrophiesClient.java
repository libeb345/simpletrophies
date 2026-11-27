package quaternary.simpletrophies;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import quaternary.simpletrophies.client.render.RenderItemStackSimpleTrophy;
import quaternary.simpletrophies.client.render.RenderTileSimpleTrophy;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyHelpers;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

import net.minecraft.network.chat.Component;

/** Client wiring: pedestal renderer, in-inventory renderer and the block tint hook. */
@EventBusSubscriber(modid = SimpleTrophies.MODID, value = Dist.CLIENT)
public final class SimpleTrophiesClient {

    private SimpleTrophiesClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SimpleTrophies.TROPHY_TILE.get(), RenderTileSimpleTrophy::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return RenderItemStackSimpleTrophy.get();
            }
        }, SimpleTrophies.TROPHY_ITEM.get());
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex == 0 && level != null && pos != null
                    && level.getBlockEntity(pos) instanceof TileSimpleTrophy trophy) {
                return trophy.data().color();
            }
            return 0xFFFFFF;
        }, SimpleTrophies.TROPHY.get());
    }

    /** Creative copy shortcut: put a ready-to-paste give command on the clipboard. */
    public static void copyTrophyCommand(TrophyData data) {
        String command = TrophyHelpers.giveCommand(data);
        Minecraft.getInstance().keyboardHandler.setClipboard(command);
        SimpleTrophies.LOG.info("[SimpleTrophies] copied trophy command: {}", command);
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(
                    Component.translatable("simple_trophies.misc.copied", command), true);
        }
    }
}
