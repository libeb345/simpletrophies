package quaternary.simpletrophies.common.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.common.block.BlockSimpleTrophy;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffectType;
import quaternary.simpletrophies.common.etc.TrophyHelpers;

/**
 * Stores the trophy payload and keeps the block state's base style in sync.
 * Mirrors the 1.12.2 tile entity, minus the loose NBT keys: the payload lives in
 * one compound tag and is written out field by field.
 */
public class TileSimpleTrophy extends BlockEntity {

    private TrophyData data = TrophyData.BLANK;
    /** Game time this trophy was placed at, synced so the client can play the reveal animation. */
    private long placedAt;
    /** Client only: how squarely the crosshair is on this trophy, lerped a quarter per tick. */
    private float focus;

    public TileSimpleTrophy(BlockPos pos, BlockState state) {
        super(SimpleTrophies.TROPHY_TILE.get(), pos, state);
    }

    public TrophyData data() {
        return data;
    }

    public long placedAt() {
        return placedAt;
    }

    public void markPlaced(long gameTime) {
        placedAt = gameTime;
        setChanged();
    }

    public float focus() {
        return focus;
    }

    public void setFocus(float newFocus) {
        focus = newFocus;
    }

    public void setData(TrophyData newData) {
        data = newData;
        Level level = getLevel();
        if (level == null) {
            return;
        }
        setChanged();
        if (level.isClientSide) {
            // The base is baked into the chunk mesh with its trim colour; a dye or a
            // payload swap has to rebuild that section or the tint goes stale.
            level.setBlocksDirty(worldPosition, getBlockState(), getBlockState());
            return;
        }
        BlockState state = getBlockState();
        BlockState updated = state;
        if (state.hasProperty(BlockSimpleTrophy.VARIANT)
                && state.getValue(BlockSimpleTrophy.VARIANT) != newData.variant()) {
            updated = updated.setValue(BlockSimpleTrophy.VARIANT, newData.variant());
        }
        boolean lit = TrophyEffectType.isLit(newData);
        if (state.hasProperty(BlockSimpleTrophy.LIT) && state.getValue(BlockSimpleTrophy.LIT) != lit) {
            updated = updated.setValue(BlockSimpleTrophy.LIT, lit);
        }
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public void applyFrom(ItemStack stack) {
        setData(TrophyHelpers.data(stack));
    }

    public ItemStack toItem() {
        return data.createStack();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        data.save(tag);
        tag.putLong("TrophyPlacedAt", placedAt);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        data = TrophyData.load(tag);
        placedAt = tag.getLong("TrophyPlacedAt");
        if (level != null && level.isClientSide) {
            level.setBlocksDirty(worldPosition, getBlockState(), getBlockState());
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
