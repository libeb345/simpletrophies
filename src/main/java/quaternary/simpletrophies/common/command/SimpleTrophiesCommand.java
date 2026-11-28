package quaternary.simpletrophies.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.common.etc.DateHelpers;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyEffect;
import quaternary.simpletrophies.common.etc.TrophyEffectType;
import quaternary.simpletrophies.common.etc.TrophyPreset;
import quaternary.simpletrophies.common.etc.TrophyVariant;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * {@code /simpletrophies give <players> <item> [variant] [@effects] [#color] [name] [| description]} — the
 * original mod deliberately ships no way to obtain trophies; the pack needs one,
 * and a command is the shape FTB Quests' command rewards can call.
 *
 * <p>Effects take optional parameters ({@code @aura(r=0.6;n=5)}) and a tier preset
 * can be dropped into the same list ({@code @tier=mythic}), which supplies the
 * base style, colour and a bundle of effects. Anything written explicitly wins
 * over the preset.
 */
public final class SimpleTrophiesCommand {

    private SimpleTrophiesCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("simpletrophies")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("item", ItemArgument.item(buildContext))
                                        .executes(ctx -> give(ctx, TrophyVariant.CLASSIC, 0xFFFFFF, "", "",
                                                List.of()))
                                        // 底座 / 颜色 / 特效 / 名字合成一个尾参数：嵌套的可选参数在 Brigadier 里
                                        // 很容易变成「尾随数据」解析错误，这里按 token 手拆更稳。
                                        .then(Commands.argument("style", StringArgumentType.greedyString())
                                                .suggests((ctx, builder) -> {
                                                    for (TrophyVariant variant : TrophyVariant.values()) {
                                                        builder.suggest(variant.getSerializedName());
                                                    }
                                                    for (ResourceLocation effect : TrophyEffect.BUILTIN) {
                                                        builder.suggest("@" + effect.getPath());
                                                    }
                                                    TrophyEffectType.keys().forEach(id -> builder.suggest(
                                                            "@" + shortName(id)));
                                                    TrophyPreset.keys().forEach(id -> builder.suggest(
                                                            "@tier=" + shortName(id)));
                                                    builder.suggest("@all");
                                                    builder.suggest("@halo(r=0.8)");
                                                    builder.suggest("@label");
                                                    builder.suggest("@label(rainbow=1;wave=1;glow=0.5)");
                                                    builder.suggest("@tier=gold,aura(n=6;c=#FFAA00)");
                                                    builder.suggest("#FFD700");
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> giveStyled(ctx,
                                                        StringArgumentType.getString(ctx, "style")))))))
                .then(Commands.literal("presets").executes(ctx ->
                        report(context(ctx), "tier presets", TrophyPreset.available())))
                .then(Commands.literal("effects").executes(ctx ->
                        report(context(ctx), "trophy effects", TrophyEffectType.available()))));
    }

    private static CommandSourceStack context(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource();
    }

    /** Prints what was parsed from the data packs — the fastest way to check a pack's json. */
    private static int report(CommandSourceStack source, String what, String ids) {
        if (ids.isEmpty()) {
            source.sendFailure(Component.literal(what + ": nothing loaded"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(what + ": " + ids), false);
        return 1;
    }

    private static String shortName(ResourceLocation id) {
        return id.getNamespace().equals(SimpleTrophies.MODID) ? id.getPath() : id.toString();
    }

    private static int giveStyled(CommandContext<CommandSourceStack> context, String style)
            throws CommandSyntaxException {
        TrophyVariant variant = TrophyVariant.CLASSIC;
        boolean variantGiven = false;
        int color = 0xFFFFFF;
        boolean colorGiven = false;
        TrophyPreset preset = null;
        List<String> effects = new ArrayList<>();
        String name = "";
        String description = "";
        boolean nameSeen = false;

        // Token order is free: @effects, @tier=, #colour and a bare base name may
        // come in any order, and every token that is not one of those is part of the
        // label. That way "@tier=gold" written after the name still counts.
        List<String> labelParts = new ArrayList<>();
        for (String token : style.trim().split("\s+")) {
            if (token.isEmpty()) {
                continue;
            }
            if (token.startsWith("@")) {
                for (String piece : token.substring(1).split(",")) {
                    String entry = piece.trim();
                    if (entry.isEmpty()) {
                        continue;
                    }
                    String tier = tierName(entry);
                    if (tier == null) {
                        effects.add(entry);
                        continue;
                    }
                    TrophyPreset found = TrophyPreset.get(tier);
                    if (found == null) {
                        String loaded = TrophyPreset.available();
                        // Say what actually loaded: an empty list means no data pack file parsed,
                        // so the id the player typed is not defined anywhere.
                        context.getSource().sendFailure(Component.translatable("simple_trophies.misc.badPreset",
                                tier, loaded.isEmpty() ? "-" : loaded));
                        return 0;
                    }
                    preset = found;
                }
                continue;
            }
            if (token.startsWith("#")) {
                color = parseColor(token);
                if (color < 0) {
                    context.getSource().sendFailure(Component.translatable("simple_trophies.misc.badColor"));
                    return 0;
                }
                colorGiven = true;
                continue;
            }
            if (!nameSeen) {
                TrophyVariant maybeVariant = tryVariant(token);
                if (maybeVariant != null) {
                    variant = maybeVariant;
                    variantGiven = true;
                    nameSeen = true;
                    continue;
                }
                TrophyPreset maybePreset = TrophyPreset.get(token);
                if (maybePreset != null) {
                    preset = maybePreset;
                    nameSeen = true;
                    continue;
                }
                nameSeen = true;
            }
            labelParts.add(token);
        }

        // 「名字 | 描述」：描述可以带空格，用竖线跟名字分开
        String label = String.join(" ", labelParts);
        int bar = label.indexOf('|');
        if (bar >= 0) {
            name = label.substring(0, bar).trim();
            description = label.substring(bar + 1).trim();
        } else {
            name = label;
        }

        if (preset != null) {
            if (!variantGiven) {
                variant = preset.variant();
            }
            if (!colorGiven) {
                color = preset.trimColor(color);
            }
        }
        // 用户写的特效排在前面，同名时用户的参数赢；预设补齐其余的
        StringBuilder dsl = new StringBuilder(String.join(",", effects));
        if (preset != null) {
            if (dsl.length() > 0) {
                dsl.append(',');
            }
            dsl.append(preset.effectsDsl());
        }
        return give(context, variant, color, name, description, FxSpec.parse(dsl.toString()));
    }

    /** {@code tier=gold} or {@code tier(gold)}; null for every other entry in the effect list. */
    private static String tierName(String entry) {
        String lower = entry.toLowerCase(Locale.ROOT);
        if (lower.startsWith("tier=")) {
            return entry.substring(5).trim();
        }
        if (lower.startsWith("tier(") && entry.endsWith(")")) {
            return entry.substring(5, entry.length() - 1).trim();
        }
        return null;
    }

    private static TrophyVariant tryVariant(String token) {
        for (TrophyVariant candidate : TrophyVariant.values()) {
            if (candidate.getSerializedName().equalsIgnoreCase(token)) {
                return candidate;
            }
        }
        return null;
    }

    private static int give(CommandContext<CommandSourceStack> context, TrophyVariant variant, int color, String name,
            String description, List<FxSpec> effects)
            throws CommandSyntaxException {
        if (color < 0) {
            context.getSource().sendFailure(Component.translatable("simple_trophies.misc.badColor"));
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        ItemStack display = ItemArgument.getItem(context, "item").createItemStack(1, false);
        TrophyData data = new TrophyData(name, description, effects, display, color, variant, DateHelpers.now(),
                true);
        ItemStack trophy = data.createStack();
        for (ServerPlayer player : targets) {
            ItemStack copy = trophy.copy();
            if (!player.getInventory().add(copy)) {
                player.drop(copy, false);
            }
        }
        context.getSource().sendSuccess(
                () -> Component.translatable("simple_trophies.misc.given", targets.size()), true);
        return targets.size();
    }

    private static int parseColor(String text) {
        String value = text.startsWith("#") ? text.substring(1) : text.startsWith("0x") ? text.substring(2) : text;
        if (value.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
