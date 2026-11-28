package quaternary.simpletrophies;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import quaternary.simpletrophies.client.ClientTrophyFx;
import quaternary.simpletrophies.client.render.RenderItemStackSimpleTrophy;
import quaternary.simpletrophies.client.render.RenderTileSimpleTrophy;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyDataReload;
import quaternary.simpletrophies.common.etc.TrophyFxHook;
import quaternary.simpletrophies.common.etc.TrophyHelpers;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/** Client wiring: pedestal renderer, in-inventory renderer and the block tint hook. */
@Mod.EventBusSubscriber(modid = SimpleTrophies.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SimpleTrophiesClient {

    static {
        // The block owns the block entity ticker and has no client classes of its
        // own; this is where the client half gets attached to it.
        TrophyFxHook.setTicker(ClientTrophyFx::tick);
    }

    private SimpleTrophiesClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SimpleTrophies.TROPHY_TILE.get(), RenderTileSimpleTrophy::new);
    }

    /** The renderer needs the definitions too, and the client has the same files. */
    @SubscribeEvent
    public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(TrophyDataReload.effects());
        event.registerReloadListener(TrophyDataReload.presets());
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

    /** The in-inventory renderer, handed to the item through {@code IClientItemExtensions}. */
    public static RenderItemStackSimpleTrophy itemRenderer() {
        return RenderItemStackSimpleTrophy.get();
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
