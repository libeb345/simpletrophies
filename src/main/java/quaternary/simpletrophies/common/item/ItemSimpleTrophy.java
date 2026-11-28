package quaternary.simpletrophies.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import quaternary.simpletrophies.SimpleTrophies;
import quaternary.simpletrophies.SimpleTrophiesClient;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.common.etc.DateHelpers;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.etc.TrophyHelpers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ItemSimpleTrophy extends BlockItem {

    public ItemSimpleTrophy(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        TrophyData data = TrophyHelpers.data(stack);
        return data.name().isEmpty() ? super.getName(stack) : Component.translatable(data.name());
    }

    /** The in-inventory renderer: 1.20.1 hands it to the item through this hook. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SimpleTrophiesClient.itemRenderer();
            }
        });
    }

    /**
     * Creative-only: an anvil rename is folded into the trophy's own name so it
     * renders without the italics vanilla gives custom-named items, exactly like
     * the original mod. {@code <CLEAR>} clears the label.
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player) || !player.isCreative()) {
            return;
        }
        if (!stack.hasCustomHoverName()) {
            return;
        }
        String literal = stack.getHoverName().getString();
        TrophyData data = TrophyHelpers.data(stack);
        data.withName("<CLEAR>".equals(literal) ? "" : literal).writeTo(stack);
        stack.removeTagKey("RepairCost");
        CompoundTag display = stack.getTagElement("display");
        if (display != null) {
            display.remove("Name");
            if (display.isEmpty()) {
                stack.removeTagKey("display");
            }
        }
    }

    /**
     * Right-clicking the air in creative copies a {@code /simpletrophies give}
     * command that recreates this trophy — the modern stand-in for the original's
     * clipboard NBT dump, and the fastest way to hand a trophy definition to a
     * quest author.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative()) {
            return super.use(level, player, hand);
        }
        if (level.isClientSide) {
            SimpleTrophiesClient.copyTrophyCommand(TrophyHelpers.data(stack));
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        TrophyData data = TrophyHelpers.data(stack);
        if (!data.display().isEmpty()) {
            tooltip.add(Component.translatable("simple_trophies.misc.tooltip.displaying",
                    Component.empty().append(data.display().getHoverName())
                            .withStyle(data.display().getRarity().color)));
            if (flag.isAdvanced()) {
                tooltip.add(TrophyHelpers.advancedItemLine(data.display()));
            }
            if (!SimpleTrophiesConfig.noTooltip() && data.showsTooltip()
                    && !(data.display().getItem() instanceof ItemSimpleTrophy)) {
                try {
                    List<Component> displayedTooltip = new ArrayList<>();
                    data.display().getItem().appendHoverText(data.display(), level, displayedTooltip, flag);
                    displayedTooltip.forEach(line -> tooltip.add(Component.literal("   ").append(line)));
                } catch (Exception ignored) {
                    SimpleTrophies.LOG.debug("Displayed item threw while building its tooltip", ignored);
                }
            }
        }
        if (!data.description().isEmpty()) {
            for (String line : data.description().split("\n")) {
                if (!line.isEmpty()) {
                    tooltip.add(Component.translatable(line).withStyle(ChatFormatting.GRAY));
                }
            }
        }
        if (flag.isAdvanced()) {
            tooltip.add(Component.literal("   " + Component.translatable("simple_trophies.misc.modelName",
                    data.variant().getSerializedName()).getString()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (flag.isAdvanced() && !data.effects().isEmpty()) {
            tooltip.add(Component.literal("   特效 / effects: " + FxSpec.toDsl(data.effects()))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (SimpleTrophiesConfig.showEarnedAt() && data.earnedAt() != 0L) {
            tooltip.add(Component.translatable("simple_trophies.misc.earnedAt",
                    DateHelpers.epochToString(data.earnedAt())));
        }
        if (SimpleTrophiesConfig.tooltipCredits()) {
            tooltip.add(Component.translatable("simple_trophies.misc.modelBy", data.variant().author)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
