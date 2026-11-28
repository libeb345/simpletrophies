package quaternary.simpletrophies.common.etc;

import net.minecraft.resources.ResourceLocation;
import quaternary.simpletrophies.SimpleTrophies;

import java.util.List;

/**
 * The built-in effect ids. Trophies are plain by default; each of these is
 * switched on per trophy with {@code @name} in the give command, optionally with
 * parameters — see {@link FxSpec}.
 */
public final class TrophyEffect {

    /** Slow spiral of coloured dust, plus a variant-specific sparkle. */
    public static final ResourceLocation AURA = id("aura");
    /** Enchantment glint on the displayed item. */
    public static final ResourceLocation GLOW = id("glow");
    /** Fast ring of dust orbiting the displayed item. */
    public static final ResourceLocation ORBIT = id("orbit");
    /** Column of light rising from the trophy. */
    public static final ResourceLocation BEAM = id("beam");
    /** The trophy block itself emits light (needs the block state, set on placement). */
    public static final ResourceLocation LIGHT = id("light");
    /** Additive ring hovering at the trophy, rendered as geometry rather than particles. */
    public static final ResourceLocation HALO = id("halo");
    /** Additive light pool on top of the pedestal. */
    public static final ResourceLocation POOL = id("pool");
    /** Styles the hover label: colours, gradient, rainbow, wave, glow, outline, position. */
    public static final ResourceLocation LABEL = id("label");

    public static final List<ResourceLocation> BUILTIN =
            List.of(AURA, GLOW, ORBIT, BEAM, LIGHT, HALO, POOL, LABEL);

    private TrophyEffect() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SimpleTrophies.MODID, path);
    }
}
