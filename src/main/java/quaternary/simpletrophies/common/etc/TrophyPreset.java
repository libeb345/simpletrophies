package quaternary.simpletrophies.common.etc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import quaternary.simpletrophies.SimpleTrophies;

import java.util.List;
import java.util.Map;

/**
 * A tier preset: a named bundle of base style, colour and effects, applied from
 * the give command with {@code @tier=name}.
 *
 * <p>Presets exist only as data: a pack writes them to
 * {@code data/<pack>/trophy_preset/<name>.json} and {@link TrophyDataReload}
 * picks them up on reload. The four the mod ships are ordinary data files under
 * its own namespace, so nothing is compiled in and there is no second copy to
 * drift. A preset expands at command time, so the trophy stores the concrete
 * effect list and keeps working if the preset is later edited or removed.
 */
public record TrophyPreset(TrophyVariant variant, String color, List<String> effects) {

    /** Folder the presets are read from: {@code data/<pack>/trophy_preset/<name>.json}. */
    public static final String FOLDER = "trophy_preset";

    public static final Codec<TrophyPreset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TrophyVariant.CODEC.optionalFieldOf("variant", TrophyVariant.CLASSIC).forGetter(TrophyPreset::variant),
            Codec.STRING.optionalFieldOf("color", "").forGetter(TrophyPreset::color),
            Codec.STRING.listOf().optionalFieldOf("effects", List.of()).forGetter(TrophyPreset::effects)
    ).apply(instance, TrophyPreset::new));

    private static Map<ResourceLocation, TrophyPreset> loaded = Map.of();

    public static void setAll(Map<ResourceLocation, TrophyPreset> presets) {
        loaded = Map.copyOf(presets);
    }

    /** The trim colour, or {@code fallback} when the preset does not name one. */
    public int trimColor(int fallback) {
        if (color.isEmpty()) {
            return fallback;
        }
        String hex = color.startsWith("#") ? color.substring(1) : color;
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException notAColour) {
            return fallback;
        }
    }

    public String effectsDsl() {
        return String.join(",", effects);
    }

    public static java.util.Set<ResourceLocation> keys() {
        return loaded.keySet();
    }

    /** Every preset id currently known, for the command's failure message and the log. */
    public static String available() {
        StringBuilder out = new StringBuilder();
        loaded.keySet().stream().sorted().forEach(id -> out.append(out.length() == 0 ? "" : ", ").append(id));
        return out.toString();
    }

    /** Resolves {@code gold} (the mod's own namespace) or {@code mypack:gold}; null when no data pack defines it. */
    public static TrophyPreset get(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(
                name.contains(":") ? name : SimpleTrophies.MODID + ":" + name);
        return id == null ? null : loaded.get(id);
    }
}
