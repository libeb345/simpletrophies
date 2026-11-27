package quaternary.simpletrophies.common.etc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import quaternary.simpletrophies.SimpleTrophies;

/**
 * The payload of one trophy. In 1.12.2 this lived as loose NBT keys on the item
 * and tile entity; it is a single data component here, so trophies survive
 * chests, quest rewards and copy/paste without any per-tick tag patching.
 *
 * <p>{@code name} is treated as a translation key first. {@code earnedAt} is in
 * seconds since the epoch, exactly like the original.
 */
public record TrophyData(String name, ItemStack display, int color, TrophyVariant variant, long earnedAt,
                         boolean showsTooltip) {

    public static final TrophyData BLANK =
            new TrophyData("", ItemStack.EMPTY, 0xFFFFFF, TrophyVariant.CLASSIC, 0L, true);

    public static final Codec<TrophyData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("name", "").forGetter(TrophyData::name),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("display", ItemStack.EMPTY).forGetter(TrophyData::display),
            Codec.INT.optionalFieldOf("color", 0xFFFFFF).forGetter(TrophyData::color),
            TrophyVariant.CODEC.optionalFieldOf("variant", TrophyVariant.CLASSIC).forGetter(TrophyData::variant),
            Codec.LONG.optionalFieldOf("earned_at", 0L).forGetter(TrophyData::earnedAt),
            Codec.BOOL.optionalFieldOf("shows_tooltip", true).forGetter(TrophyData::showsTooltip)
    ).apply(instance, TrophyData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TrophyData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TrophyData decode(RegistryFriendlyByteBuf buf) {
            return new TrophyData(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readInt(),
                    TrophyVariant.STREAM_CODEC.decode(buf),
                    buf.readLong(),
                    buf.readBoolean());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, TrophyData data) {
            ByteBufCodecs.STRING_UTF8.encode(buf, data.name());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.display());
            buf.writeInt(data.color());
            TrophyVariant.STREAM_CODEC.encode(buf, data.variant());
            buf.writeLong(data.earnedAt());
            buf.writeBoolean(data.showsTooltip());
        }
    };

    public TrophyData withName(String newName) {
        return new TrophyData(newName, display, color, variant, earnedAt, showsTooltip);
    }

    public TrophyData withDisplay(ItemStack stack) {
        return new TrophyData(name, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1), color, variant,
                earnedAt, showsTooltip);
    }

    public TrophyData withColor(int rgb) {
        return new TrophyData(name, display, rgb & 0xFFFFFF, variant, earnedAt, showsTooltip);
    }

    public TrophyData withVariant(TrophyVariant newVariant) {
        return new TrophyData(name, display, color, newVariant, earnedAt, showsTooltip);
    }

    public ItemStack createStack() {
        ItemStack stack = new ItemStack(SimpleTrophies.TROPHY_ITEM.get());
        stack.set(SimpleTrophies.TROPHY_DATA.get(), this);
        return stack;
    }
}
