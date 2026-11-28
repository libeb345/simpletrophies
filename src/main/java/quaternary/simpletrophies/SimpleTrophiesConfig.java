package quaternary.simpletrophies;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-side switches kept from the original mod. Values are read through the
 * {@code get} helpers because Minecraft touches tooltips and renderers long
 * before (and, on a dedicated server, without) the client config being loaded.
 */
public final class SimpleTrophiesConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue SHOW_EARNED_AT;
    private static final ForgeConfigSpec.BooleanValue TOOLTIP_CREDITS;
    private static final ForgeConfigSpec.BooleanValue NO_TOOLTIP;
    private static final ForgeConfigSpec.BooleanValue SKIP_BLOCK_ITEMS;
    private static final ForgeConfigSpec.BooleanValue SKIP_ITEM_ITEMS;
    private static final ForgeConfigSpec.BooleanValue SKIP_ITEM_BASES;
    private static final ForgeConfigSpec.BooleanValue SKIP_EFFECT_PARTICLES;
    private static final ForgeConfigSpec.BooleanValue SKIP_GEOMETRY_FX;
    private static final ForgeConfigSpec.IntValue EFFECT_RANGE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("client");
        SHOW_EARNED_AT = builder
                .comment("Show the date and time a trophy was earned on its tooltip and on hover.")
                .define("showEarnedAt", true);
        TOOLTIP_CREDITS = builder
                .comment("Display the author of trophy models on their tooltips.")
                .define("tooltipCredits", false);
        builder.push("perf");
        SKIP_BLOCK_ITEMS = builder
                .comment("Don't show the items on top of trophies placed in the world.")
                .define("skipBlockItems", false);
        SKIP_ITEM_ITEMS = builder
                .comment("Don't show the items on top of trophies in inventories and GUIs.")
                .define("skipItemItems", false);
        SKIP_ITEM_BASES = builder
                .comment("Don't show trophy bases in inventories and GUIs.")
                .define("skipItemBases", false);
        builder.push("effects");
        SKIP_EFFECT_PARTICLES = builder
                .comment("Don't emit the particle half of trophy effects (aura, orbit, beam sparkles).")
                .define("skipEffectParticles", false);
        SKIP_GEOMETRY_FX = builder
                .comment("Don't draw the geometry half of trophy effects (halo, beam shaft, light pool).")
                .define("skipGeometryFx", false);
        EFFECT_RANGE = builder
                .comment("Trophies further away than this many blocks stop emitting particles.")
                .defineInRange("effectRange", 32, 4, 128);
        builder.pop();
        NO_TOOLTIP = builder
                .comment("Emergency killswitch for trophies repeating their displayed item's tooltip.")
                .define("noTooltip", false);
        builder.pop();
        builder.pop();
        SPEC = builder.build();
    }

    private SimpleTrophiesConfig() {
    }

    private static boolean read(ForgeConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    public static boolean showEarnedAt() {
        return read(SHOW_EARNED_AT, true);
    }

    public static boolean tooltipCredits() {
        return read(TOOLTIP_CREDITS, false);
    }

    public static boolean noTooltip() {
        return read(NO_TOOLTIP, false);
    }

    public static boolean skipBlockItems() {
        return read(SKIP_BLOCK_ITEMS, false);
    }

    public static boolean skipItemItems() {
        return read(SKIP_ITEM_ITEMS, false);
    }

    public static boolean skipItemBases() {
        return read(SKIP_ITEM_BASES, false);
    }

    public static boolean skipEffectParticles() {
        return read(SKIP_EFFECT_PARTICLES, false);
    }

    public static boolean skipGeometryFx() {
        return read(SKIP_GEOMETRY_FX, false);
    }

    public static int effectRange() {
        try {
            return EFFECT_RANGE.get();
        } catch (IllegalStateException notLoaded) {
            return 32;
        }
    }
}
