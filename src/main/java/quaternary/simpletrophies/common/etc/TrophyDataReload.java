package quaternary.simpletrophies.common.etc;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import quaternary.simpletrophies.SimpleTrophies;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reads the data driven definitions: {@code data/<pack>/trophy_effect/<name>.json}
 * and {@code data/<pack>/trophy_preset/<name>.json}.
 *
 * <p>These are ordinary resources parsed on each reload, not a datapack registry.
 * That keeps the client and the server reading the same files — the client needs
 * the effect geometry and the server needs the light levels — with no registry key
 * to line up against a directory and no sync step in between. Both sides get the
 * listeners: the server through {@link AddReloadListenerEvent}, the client through
 * {@code RegisterClientReloadListenersEvent} in {@code SimpleTrophiesClient}.
 */
public final class TrophyDataReload {

    private static final Gson GSON = new Gson();

    private TrophyDataReload() {
    }

    public static void registerServer(AddReloadListenerEvent event) {
        event.addListener(effects());
        event.addListener(presets());
    }

    public static PreparableReloadListener effects() {
        return new JsonSet<>(TrophyEffectType.FOLDER, TrophyEffectType.CODEC, TrophyEffectType::setAll,
                "trophy effects");
    }

    public static PreparableReloadListener presets() {
        return new JsonSet<>(TrophyPreset.FOLDER, TrophyPreset.CODEC, TrophyPreset::setAll, "tier presets");
    }

    /** One folder of definitions, parsed with one codec and handed to one setter. */
    private static final class JsonSet<T> extends SimpleJsonResourceReloadListener {

        private final Codec<T> codec;
        private final Consumer<Map<ResourceLocation, T>> setter;
        private final String what;

        private JsonSet(String folder, Codec<T> codec, Consumer<Map<ResourceLocation, T>> setter, String what) {
            super(GSON, folder);
            this.codec = codec;
            this.setter = setter;
            this.what = what;
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager,
                ProfilerFiller profiler) {
            Map<ResourceLocation, T> parsed = new HashMap<>();
            files.forEach((id, json) -> codec.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> SimpleTrophies.LOG.error("[SimpleTrophies] bad {} at {}: {}",
                            what, id, error))
                    .ifPresent(value -> parsed.put(id, value)));
            setter.accept(parsed);
            SimpleTrophies.LOG.info("[SimpleTrophies] {} loaded from data packs: {}", what, parsed.keySet());
        }
    }
}
