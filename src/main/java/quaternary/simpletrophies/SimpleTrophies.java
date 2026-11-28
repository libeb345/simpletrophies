package quaternary.simpletrophies;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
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

/**
 * Simple Trophies, ported to 1.20.1 Forge.
 *
 * <p>The original mod is Copyright quaternary and licensed under the MPL-2.0
 * (see LICENSE.md). The 1.12.2 sources were replaced by this port; the block
 * models, textures and translations are the original assets, unchanged.
 */
@Mod(SimpleTrophies.MODID)
public final class SimpleTrophies {

    public static final String MODID = "simple_trophies";
    public static final String NAME = "Simple Trophies";
    public static final String VERSION = "1.2.4";

    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<BlockSimpleTrophy> TROPHY = BLOCKS.register("trophy",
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

    public static final RegistryObject<ItemSimpleTrophy> TROPHY_ITEM = ITEMS.register("trophy",
            () -> new ItemSimpleTrophy(TROPHY.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<TileSimpleTrophy>> TROPHY_TILE =
            BLOCK_ENTITIES.register("trophy",
                    () -> BlockEntityType.Builder.of(TileSimpleTrophy::new, TROPHY.get()).build(null));

    private static final RegistryObject<CreativeModeTab> TAB = TABS.register("trophies",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.simple_trophies.trophies"))
                    .icon(() -> TrophyData.BLANK.withVariant(TrophyVariant.GOLD).createStack())
                    .displayItems((params, output) -> {
                        for (TrophyVariant variant : TrophyVariant.values()) {
                            output.accept(TrophyData.BLANK.withVariant(variant).createStack());
                        }
                    })
                    .build());

    public SimpleTrophies() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SimpleTrophiesConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(TrophyDataReload::registerServer);
        MinecraftForge.EVENT_BUS.addListener(SimpleTrophies::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(SimpleTrophies::onLevelLoad);
        LOG.info("[SimpleTrophies] {} {} loaded (1.20.1 Forge port)", NAME, VERSION);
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
