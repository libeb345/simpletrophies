package quaternary.simpletrophies;

import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import quaternary.simpletrophies.common.block.BlockSimpleTrophy;
import quaternary.simpletrophies.common.command.SimpleTrophiesCommand;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyDataReload;
import quaternary.simpletrophies.common.etc.TrophyEffectType;
import quaternary.simpletrophies.common.etc.TrophyPreset;
import quaternary.simpletrophies.common.etc.TrophyVariant;
import quaternary.simpletrophies.common.item.ItemSimpleTrophy;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

import java.util.function.Supplier;

/**
 * Simple Trophies, ported to 1.21.1 NeoForge.
 *
 * <p>The original mod is Copyright quaternary and licensed under the MPL-2.0
 * (see LICENSE.md). The 1.12.2 sources were replaced by this port; the block
 * models, textures and translations are the original assets, unchanged.
 */
@Mod(SimpleTrophies.MODID)
public final class SimpleTrophies {

    public static final String MODID = "simple_trophies";
    public static final String NAME = "Simple Trophies";
    public static final String VERSION = "1.2.3";

    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<BlockSimpleTrophy> TROPHY = BLOCKS.register("trophy",
            () -> new BlockSimpleTrophy(BlockBehaviour.Properties.of()
                    .strength(2.0F, 1.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .noLootTable()
                    .lightLevel(state -> !state.getValue(BlockSimpleTrophy.LIT) ? 0
                            : switch (state.getValue(BlockSimpleTrophy.VARIANT)) {
                                case NEON -> 11;
                                case GOLD, SILVER -> 8;
                                case OBSIDIAN -> 6;
                                case CLASSIC -> 4;
                            })));

    public static final DeferredItem<ItemSimpleTrophy> TROPHY_ITEM = ITEMS.register("trophy",
            () -> new ItemSimpleTrophy(TROPHY.get(), new Item.Properties()));

    public static final Supplier<BlockEntityType<TileSimpleTrophy>> TROPHY_TILE = BLOCK_ENTITIES.register("trophy",
            () -> BlockEntityType.Builder.of(TileSimpleTrophy::new, TROPHY.get()).build(null));

    public static final Supplier<DataComponentType<TrophyData>> TROPHY_DATA = COMPONENTS.register("trophy",
            () -> DataComponentType.<TrophyData>builder()
                    .persistent(TrophyData.CODEC)
                    .networkSynchronized(TrophyData.STREAM_CODEC)
                    .build());

    private static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("trophies",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.simple_trophies.trophies"))
                    .icon(() -> TrophyData.BLANK.withVariant(TrophyVariant.GOLD).createStack())
                    .displayItems((params, output) -> {
                        for (TrophyVariant variant : TrophyVariant.values()) {
                            output.accept(TrophyData.BLANK.withVariant(variant).createStack());
                        }
                    })
                    .build());

    public SimpleTrophies(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        TABS.register(modBus);
        container.registerConfig(ModConfig.Type.CLIENT, SimpleTrophiesConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(TrophyDataReload::registerServer);
        NeoForge.EVENT_BUS.addListener(SimpleTrophies::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(SimpleTrophies::onLevelLoad);
        LOG.info("[SimpleTrophies] {} {} loaded (1.21.1 NeoForge port)", NAME, VERSION);
    }

    /**
     * {@code data/<pack>/simple_trophies/{effect,preset}/<name>.json} —
     * effects and tier presets a pack adds without touching Java.
     */
    private static void onRegisterCommands(RegisterCommandsEvent event) {
        SimpleTrophiesCommand.register(event.getDispatcher(), event.getBuildContext());
    }

    /** Says once per world load which data driven effects and presets were actually parsed. */
    private static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        LOG.info("[SimpleTrophies] loaded effects: [{}]", TrophyEffectType.available());
        LOG.info("[SimpleTrophies] loaded presets: [{}]", TrophyPreset.available());
    }

}
