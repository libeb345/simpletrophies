package quaternary.simpletrophies.common.etc;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The three pedestal designs, in the original mod's order and names. */
public enum TrophyVariant implements StringRepresentable {

    CLASSIC("classic", "quaternary"),
    NEON("neon", "0x00FF00"),
    GOLD("gold", "0x00FF00"),
    SILVER("silver", "0x00FF00"),
    OBSIDIAN("obsidian", "0x00FF00");

    public static final Codec<TrophyVariant> CODEC = StringRepresentable.fromEnum(TrophyVariant::values);
    public static final StreamCodec<ByteBuf, TrophyVariant> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(TrophyVariant::fromString, TrophyVariant::getSerializedName);

    private final String name;
    public final String author;

    TrophyVariant(String name, String author) {
        this.name = name;
        this.author = author;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static TrophyVariant fromString(String name) {
        if (name == null || name.isEmpty()) {
            return CLASSIC;
        }
        for (TrophyVariant variant : values()) {
            if (variant.name.equals(name)) {
                return variant;
            }
        }
        return CLASSIC;
    }
}
