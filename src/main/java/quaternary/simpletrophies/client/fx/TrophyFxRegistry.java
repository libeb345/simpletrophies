package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;

import java.util.HashMap;
import java.util.Map;

/**
 * Effect id to implementation. Compiled effects live in {@link BuiltinFx}; any id
 * that is not registered here is looked up in the data pack effect files, so a
 * pack can add effects without a line of Java.
 */
public final class TrophyFxRegistry {

    private static final Map<ResourceLocation, TrophyFxRenderer> RENDERERS = new HashMap<>();
    private static final TrophyFxRenderer DATA_DRIVEN = new DataDrivenEffect();
    private static boolean initialised;

    private TrophyFxRegistry() {
    }

    private static void ensureInitialised() {
        if (initialised) {
            return;
        }
        initialised = true;
        BuiltinFx.register();
    }

    public static void register(ResourceLocation id, TrophyFxRenderer renderer) {
        RENDERERS.put(id, renderer);
    }

    public static void emit(ClientLevel level, BlockPos pos, TrophyData data, long tick, float focus) {
        ensureInitialised();
        if (SimpleTrophiesConfig.skipEffectParticles()) {
            return;
        }
        for (FxSpec spec : data.effects()) {
            renderer(spec).emit(level, pos, data, spec, tick, focus);
        }
    }

    public static void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
            TrophyData data, float time, float focus, int packedLight) {
        ensureInitialised();
        if (SimpleTrophiesConfig.skipGeometryFx()) {
            return;
        }
        for (FxSpec spec : data.effects()) {
            renderer(spec).render(pose, buffer, level, pos, data, spec, time, focus, packedLight);
        }
    }

    private static TrophyFxRenderer renderer(FxSpec spec) {
        TrophyFxRenderer builtin = RENDERERS.get(spec.id());
        return builtin != null ? builtin : DATA_DRIVEN;
    }
}
