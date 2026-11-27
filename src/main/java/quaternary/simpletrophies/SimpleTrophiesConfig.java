package quaternary.simpletrophies;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-side switches kept from the original mod. Values are read through the
 * {@code get} helpers because Minecraft touches tooltips and renderers long
 * before (and, on a dedicated server, without) the client config being loaded.
 */
public final class SimpleTrophiesConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue SHOW_EARNED_AT;
    private static final ModConfigSpec.BooleanValue TOOLTIP_CREDITS;
    private static final ModConfigSpec.BooleanValue NO_TOOLTIP;
    private static final ModConfigSpec.BooleanValue SKIP_BLOCK_ITEMS;
    private static final ModConfigSpec.BooleanValue SKIP_ITEM_ITEMS;
    private static final ModConfigSpec.BooleanValue SKIP_ITEM_BASES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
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
        NO_TOOLTIP = builder
                .comment("Emergency killswitch for trophies repeating their displayed item's tooltip.")
                .define("noTooltip", false);
        builder.pop();
        builder.pop();
        SPEC = builder.build();
    }

    private SimpleTrophiesConfig() {
    }

    private static boolean read(ModConfigSpec.BooleanValue value, boolean fallback) {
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
}
