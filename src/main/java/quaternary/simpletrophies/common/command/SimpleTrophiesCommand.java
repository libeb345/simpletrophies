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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import quaternary.simpletrophies.common.etc.DateHelpers;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyVariant;

import java.util.Collection;

/**
 * {@code /simpletrophies give <players> <item> [variant] [color] [name]} — the
 * original mod deliberately ships no way to obtain trophies; the pack needs one,
 * and a command is the shape FTB Quests' command rewards can call.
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
                                        .executes(ctx -> give(ctx, TrophyVariant.CLASSIC, 0xFFFFFF, ""))
                                        // 底座 / 颜色 / 名字合成一个尾参数：嵌套的可选参数在 Brigadier 里
                                        // 很容易变成「尾随数据」解析错误，这里按 token 手拆更稳。
                                        .then(Commands.argument("style", StringArgumentType.greedyString())
                                                .suggests((ctx, builder) -> builder
                                                        .suggest("classic").suggest("neon").suggest("gold")
                                                        .suggest("silver").suggest("obsidian")
                                                        .suggest("#FFD700").buildFuture())
                                                .executes(ctx -> giveStyled(ctx,
                                                        StringArgumentType.getString(ctx, "style"))))))));
    }

    private static int giveStyled(CommandContext<CommandSourceStack> context, String style)
            throws CommandSyntaxException {
        TrophyVariant variant = TrophyVariant.CLASSIC;
        int color = 0xFFFFFF;
        String name = "";
        String rest = style.trim();
        if (!rest.isEmpty()) {
            String[] head = rest.split("\s+", 2);
            TrophyVariant parsed = tryVariant(head[0]);
            if (parsed != null) {
                variant = parsed;
                rest = head.length > 1 ? head[1] : "";
            }
            if (!rest.isEmpty()) {
                String[] second = rest.split("\s+", 2);
                if (second[0].startsWith("#")) {
                    color = parseColor(second[0]);
                    if (color < 0) {
                        context.getSource().sendFailure(Component.translatable("simple_trophies.misc.badColor"));
                        return 0;
                    }
                    rest = second.length > 1 ? second[1] : "";
                }
            }
            name = rest;
        }
        return give(context, variant, color, name);
    }

    private static TrophyVariant tryVariant(String token) {
        for (TrophyVariant candidate : TrophyVariant.values()) {
            if (candidate.getSerializedName().equalsIgnoreCase(token)) {
                return candidate;
            }
        }
        return null;
    }

    private static int give(CommandContext<CommandSourceStack> context, TrophyVariant variant, int color, String name)
            throws CommandSyntaxException {
        if (color < 0) {
            context.getSource().sendFailure(Component.translatable("simple_trophies.misc.badColor"));
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        ItemStack display = ItemArgument.getItem(context, "item").createItemStack(1, false);
        TrophyData data = new TrophyData(name, display, color, variant, DateHelpers.now(), true);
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
