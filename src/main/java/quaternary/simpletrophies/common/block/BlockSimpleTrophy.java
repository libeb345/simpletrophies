package quaternary.simpletrophies.common.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffectType;
import quaternary.simpletrophies.common.etc.TrophyFxHook;
import quaternary.simpletrophies.common.etc.TrophyHelpers;
import quaternary.simpletrophies.common.etc.TrophyVariant;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The trophy pedestal. The base is rendered by the ordinary block-model pipeline
 * (so a room full of trophies costs what a room full of stone does); its trim
 * colour comes from the registered block colour hook, and the block entity marks
 * its section dirty whenever that colour changes.
 *
 * <p>Effects are not driven from {@code animateTick}: vanilla only hands a given
 * block position an {@code animateTick} call a couple of times per second, which
 * is far too sparse for a spiral. The block entity ticks instead (client only),
 * and {@link TrophyFxHook} forwards those ticks to the effect pipeline.
 */
public class BlockSimpleTrophy extends Block implements EntityBlock {

    public static final EnumProperty<TrophyVariant> VARIANT =
            EnumProperty.create("trophy_variant", TrophyVariant.class);
    /** Whether the trophy carries the {@code light} effect; block light level can only depend on state. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 6.0D, 16.0D);

    public BlockSimpleTrophy(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(VARIANT, TrophyVariant.CLASSIC)
                .setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(BlockSimpleTrophy::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileSimpleTrophy(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!level.isClientSide) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof TileSimpleTrophy trophy) {
                TrophyFxHook.tick(tickLevel, pos, trophy);
            }
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        TrophyData data = TrophyHelpers.data(context.getItemInHand());
        return defaultBlockState()
                .setValue(VARIANT, data.variant())
                .setValue(LIT, TrophyEffectType.isLit(data));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof TileSimpleTrophy trophy) {
            // The reveal animation is driven off this stamp, and game time is the one
            // clock both sides agree on.
            trophy.markPlaced(level.getGameTime());
            trophy.applyFrom(stack);
            if (!level.isClientSide && !TrophyHelpers.data(stack).effects().isEmpty()) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.35F);
            }
        }
    }

    /**
     * Creative-only, exactly like the original mod: a dye recolours the inner ring,
     * any other held item becomes the piece displayed on the pedestal.
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TileSimpleTrophy trophy)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.isCreative()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        TrophyData data = trophy.data();
        if (stack.getItem() instanceof DyeItem dyeItem) {
            DyeColor dyeColor = dyeItem.getDyeColor();
            trophy.setData(data.withColor(dyeColor.getTextureDiffuseColor()));
        } else if (!stack.isEmpty()) {
            trophy.setData(data.withDisplay(stack));
        } else {
            trophy.setData(data);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TileSimpleTrophy trophy) {
            return List.of(trophy.toItem());
        }
        return List.of(new ItemStack(SimpleTrophies.TROPHY_ITEM.get()));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof TileSimpleTrophy trophy) {
            return trophy.toItem();
        }
        return new ItemStack(SimpleTrophies.TROPHY_ITEM.get());
    }
}
