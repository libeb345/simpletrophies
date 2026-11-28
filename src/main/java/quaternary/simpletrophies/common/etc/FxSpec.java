package quaternary.simpletrophies.common.etc;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import quaternary.simpletrophies.SimpleTrophies;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One effect switched on for a trophy: which effect, plus the parameters that
 * shape it. Everything lives in the data component, so two trophies with the
 * same base can look completely different.
 *
 * <p>In commands and in NBT this is written as {@code name(k=v;k=v)}, e.g.
 * {@code aura(r=0.6;n=5;c=#FFAA00)}. Effect names without a namespace belong to
 * this mod; unknown names are kept so a trophy from a newer version survives a
 * round trip through an older one.
 */
public record FxSpec(ResourceLocation id, Map<String, String> params) {

    public static final Codec<FxSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(FxSpec::id),
            Codec.unboundedMap(Codec.STRING, Codec.STRING)
                    .optionalFieldOf("params", Map.of()).forGetter(FxSpec::params)
    ).apply(instance, FxSpec::new));

    /** Accepts the current list form and the bare comma separated string the 1.2.3 port wrote. */
    public static final Codec<List<FxSpec>> LIST_CODEC = Codec.either(Codec.STRING, CODEC.listOf())
            .xmap(both -> both.map(FxSpec::parse, list -> list), Either::right);

    public static final StreamCodec<ByteBuf, List<FxSpec>> LIST_STREAM_CODEC = new StreamCodec<>() {
        @Override
        public List<FxSpec> decode(ByteBuf buf) {
            int size = ByteBufCodecs.VAR_INT.decode(buf);
            List<FxSpec> specs = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                ResourceLocation id = ResourceLocation.STREAM_CODEC.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                Map<String, String> params = new LinkedHashMap<>();
                for (int param = 0; param < count; param++) {
                    params.put(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf));
                }
                specs.add(new FxSpec(id, Map.copyOf(params)));
            }
            return List.copyOf(specs);
        }

        @Override
        public void encode(ByteBuf buf, List<FxSpec> specs) {
            ByteBufCodecs.VAR_INT.encode(buf, specs.size());
            for (FxSpec spec : specs) {
                ResourceLocation.STREAM_CODEC.encode(buf, spec.id());
                ByteBufCodecs.VAR_INT.encode(buf, spec.params().size());
                for (Map.Entry<String, String> param : spec.params().entrySet()) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, param.getKey());
                    ByteBufCodecs.STRING_UTF8.encode(buf, param.getValue());
                }
            }
        }
    };

    public static FxSpec of(ResourceLocation id) {
        return new FxSpec(id, Map.of());
    }

    /** A numeric parameter, or the fallback when it is missing or not a number. */
    public float num(String key, float fallback) {
        String value = params.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException notANumber) {
            return fallback;
        }
    }

    /** A string parameter such as {@code particle=minecraft:end_rod}. */
    public String str(String key, String fallback) {
        return params.getOrDefault(key, fallback);
    }

    /**
     * A switch such as {@code rainbow=1} — or the bare {@code rainbow}, which the
     * parser keeps as the value {@code 1}. Absent and unrecognised values give
     * the fallback.
     */
    public boolean bool(String key, boolean fallback) {
        String value = params.get(key);
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        if (value.equals("1") || value.equalsIgnoreCase("true") || value.equalsIgnoreCase("yes")
                || value.equalsIgnoreCase("on")) {
            return true;
        }
        if (value.equals("0") || value.equalsIgnoreCase("false") || value.equalsIgnoreCase("off")) {
            return false;
        }
        return fallback;
    }

    /** The effect colour: {@code c=#RRGGBB}, else the trophy's own trim colour. */
    public int color(int fallback) {
        String value = params.get("c");
        if (value == null) {
            return fallback;
        }
        String hex = value.startsWith("#") ? value.substring(1)
                : value.startsWith("0x") ? value.substring(2) : value;
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException notAColour) {
            return fallback;
        }
    }

    /** An alpha-capable colour: {@code #RRGGBB} keeps the fallback's alpha, {@code #AARRGGBB} replaces it. */
    public int argb(String key, int fallback) {
        String value = params.get(key);
        if (value == null) {
            return fallback;
        }
        String hex = value.startsWith("#") ? value.substring(1)
                : value.startsWith("0x") ? value.substring(2) : value;
        try {
            int parsed = Integer.parseInt(hex, 16);
            return hex.length() == 8 ? parsed : (fallback & 0xFF000000) | (parsed & 0xFFFFFF);
        } catch (NumberFormatException notAColour) {
            return fallback;
        }
    }

    public String shortName() {
        return id.getNamespace().equals(SimpleTrophies.MODID) ? id.getPath() : id.toString();
    }

    @Override
    public String toString() {
        if (params.isEmpty()) {
            return shortName();
        }
        StringBuilder out = new StringBuilder(shortName()).append('(');
        boolean first = true;
        for (Map.Entry<String, String> param : params.entrySet()) {
            if (!first) {
                out.append(';');
            }
            first = false;
            out.append(param.getKey()).append('=').append(param.getValue());
        }
        return out.append(')').toString();
    }

    /** Parses {@code aura, halo(r=0.8), myspack:rune}; {@code all} expands to every built-in. */
    public static List<FxSpec> parse(String dsl) {
        if (dsl == null || dsl.isBlank()) {
            return List.of();
        }
        List<FxSpec> specs = new ArrayList<>();
        for (String token : dsl.split(",")) {
            String entry = token.trim();
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.equalsIgnoreCase("all")) {
                for (ResourceLocation id : TrophyEffect.BUILTIN) {
                    specs.add(of(id));
                }
                continue;
            }
            int paren = entry.indexOf('(');
            String name = (paren < 0 ? entry : entry.substring(0, paren)).trim();
            ResourceLocation id = ResourceLocation.tryParse(
                    name.contains(":") ? name : SimpleTrophies.MODID + ":" + name);
            if (id == null) {
                continue;
            }
            Map<String, String> params = new LinkedHashMap<>();
            if (paren >= 0) {
                int close = entry.lastIndexOf(')');
                String body = entry.substring(paren + 1, close > paren ? close : entry.length());
                for (String pair : body.split(";")) {
                    int equals = pair.indexOf('=');
                    String key;
                    String value;
                    if (equals > 0) {
                        key = pair.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                        value = pair.substring(equals + 1).trim();
                    } else {
                        // A bare flag: @label(rainbow;wave) means rainbow=1;wave=1.
                        key = pair.trim().toLowerCase(Locale.ROOT);
                        value = "1";
                    }
                    if (!key.isEmpty() && !value.isEmpty()) {
                        params.put(key, value);
                    }
                }
            }
            if (specs.stream().noneMatch(existing -> existing.id().equals(id))) {
                specs.add(new FxSpec(id, Map.copyOf(params)));
            }
        }
        return List.copyOf(specs);
    }

    /** Renders a list back into the command/NBT syntax, which is also what the creative copy prints. */
    public static String toDsl(List<FxSpec> specs) {
        StringBuilder out = new StringBuilder();
        for (FxSpec spec : specs) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(spec);
        }
        return out.toString();
    }
}
