package quaternary.simpletrophies.common.etc;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import quaternary.simpletrophies.SimpleTrophies;

/** Text and stack helpers shared by the item, the block and the renderers. */
public final class TrophyHelpers {

    private TrophyHelpers() {
    }

    public static TrophyData data(ItemStack stack) {
        return stack.getOrDefault(SimpleTrophies.TROPHY_DATA.get(), TrophyData.BLANK);
    }

    public static Component displayName(TrophyData data) {
        Component name = data.name().isEmpty()
                ? Component.translatable("block.simple_trophies.trophy")
                : Component.translatable(data.name());
        if (data.color() != 0xFFFFFF) {
            return name.copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(data.color())));
        }
        return name;
    }

    /** A ready-to-paste command that recreates this trophy; used by the creative copy shortcut. */
    public static String giveCommand(TrophyData data) {
        StringBuilder command = new StringBuilder("/simpletrophies give @s ");
        command.append(data.display().isEmpty() ? "minecraft:air" : net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(data.display().getItem()).toString());
        command.append(' ').append(data.variant().getSerializedName());
        command.append(String.format(" #%06X", data.color()));
        if (!data.effects().isEmpty()) {
            command.append(" @").append(FxSpec.toDsl(data.effects()));
        }
        if (!data.name().isEmpty()) {
            command.append(' ').append(data.name());
        }
        if (!data.description().isEmpty()) {
            command.append(" | ").append(data.description());
        }
        return command.toString();
    }

    public static Component advancedItemLine(ItemStack stack) {
        return Component.literal("   ")
                .append(Component.literal(String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(stack.getItem()))).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" (#" + net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getId(stack.getItem()) + ')').withStyle(ChatFormatting.DARK_GRAY));
    }
}
