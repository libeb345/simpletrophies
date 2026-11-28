package quaternary.simpletrophies.common.etc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import quaternary.simpletrophies.SimpleTrophies;

import java.util.List;
import java.util.Optional;

/**
 * The payload of one trophy. In 1.12.2 this lived as loose NBT keys on the item
 * and tile entity; it is one compound tag here, so a trophy travels through
 * chests, quest rewards and copy/paste without any per-tick tag patching.
 *
 * <p>{@code name} and {@code description} are treated as translation keys first;
 * a literal string falls through unchanged. The description may contain newlines.
 * {@code earnedAt} is in seconds since the epoch, exactly like the original.
 */
public record TrophyData(String name, String description, List<FxSpec> effects, ItemStack display, int color,
                         TrophyVariant variant, long earnedAt, boolean showsTooltip) {

    /** Tag key the payload lives under on an item stack. */
    public static final String TAG = "Trophy";

    public static final TrophyData BLANK =
            new TrophyData("", "", List.of(), ItemStack.EMPTY, 0xFFFFFF, TrophyVariant.CLASSIC, 0L, true);

    public TrophyData withName(String newName) {
        return new TrophyData(newName, description, effects, display, color, variant, earnedAt, showsTooltip);
    }

    public TrophyData withDisplay(ItemStack stack) {
        return new TrophyData(name, description, effects, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1),
                color, variant, earnedAt, showsTooltip);
    }

    public TrophyData withColor(int rgb) {
        return new TrophyData(name, description, effects, display, rgb & 0xFFFFFF, variant, earnedAt, showsTooltip);
    }

    public TrophyData withVariant(TrophyVariant newVariant) {
        return new TrophyData(name, description, effects, display, color, newVariant, earnedAt, showsTooltip);
    }

    public boolean hasEffect(ResourceLocation effect) {
        for (FxSpec spec : effects) {
            if (spec.id().equals(effect)) {
                return true;
            }
        }
        return false;
    }

    /** The spec for an effect this trophy carries, or empty when it does not. */
    public Optional<FxSpec> effect(ResourceLocation id) {
        for (FxSpec spec : effects) {
            if (spec.id().equals(id)) {
                return Optional.of(spec);
            }
        }
        return Optional.empty();
    }

    /** Writes the payload into {@code tag}; the block entity and the item stack share this format. */
    public void save(CompoundTag tag) {
        tag.putString("TrophyName", name);
        tag.putString("TrophyDescription", description);
        tag.putString("TrophyEffects", FxSpec.toDsl(effects));
        if (!display.isEmpty()) {
            tag.put("TrophyItem", display.save(new CompoundTag()));
        }
        tag.putInt("TrophyColor", color);
        tag.putString("TrophyVariant", variant.getSerializedName());
        tag.putLong("TrophyEarnedAt", earnedAt);
        tag.putBoolean("TrophyShowsTooltip", showsTooltip);
    }

    /** Reads a payload written by {@link #save}; missing keys fall back to the blank trophy. */
    public static TrophyData load(CompoundTag tag) {
        ItemStack display = tag.contains("TrophyItem", 10)
                ? ItemStack.of(tag.getCompound("TrophyItem"))
                : ItemStack.EMPTY;
        return new TrophyData(
                tag.getString("TrophyName"),
                tag.getString("TrophyDescription"),
                FxSpec.parse(tag.getString("TrophyEffects")),
                display,
                tag.contains("TrophyColor") ? tag.getInt("TrophyColor") : 0xFFFFFF,
                TrophyVariant.fromString(tag.getString("TrophyVariant")),
                tag.getLong("TrophyEarnedAt"),
                !tag.contains("TrophyShowsTooltip") || tag.getBoolean("TrophyShowsTooltip"));
    }

    /** The payload on an item stack, or the blank trophy when it carries none. */
    public static TrophyData of(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag == null ? BLANK : load(tag);
    }

    /** Stores the payload on an item stack. */
    public void writeTo(ItemStack stack) {
        save(stack.getOrCreateTagElement(TAG));
    }

    public ItemStack createStack() {
        ItemStack stack = new ItemStack(SimpleTrophies.TROPHY_ITEM.get());
        writeTo(stack);
        return stack;
    }
}
