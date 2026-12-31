package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Product;
import com.thefarawaydev.ergon.pattern.Stat;
import com.thefarawaydev.ergon.pattern.Trait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/** Holds the form (eidos) of one item or fluid. Everything about it lives in {@link CoreData}. */
public class CoreItem extends Item {
    public CoreItem(Properties p) {
        super(p);
    }

    @Override
    public Component getName(ItemStack stack) {
        return CoreData.of(stack).name();
    }

    //#if MC<12001
    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> list) {
        if (tab == ModContent.TAB || tab == CreativeModeTab.TAB_SEARCH) ModContent.allCores(list::add);
    }
    //#endif

    @Override
    //#if MC>=12100
    //$$ public void appendHoverText(ItemStack stack, Item.TooltipContext level, List<Component> lines, TooltipFlag flag) {
    //#else
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        //#endif
        CoreData core = CoreData.of(stack);
        Pattern pattern = core.pattern();
        if (pattern == null) return;
        if (core.isBlank()) {
            lines.add(Compat.tr("tooltip.ergon.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(pattern.tier().title());
        Product product = core.product();
        if (product != null) {
            double amount = core.amountPerRun(1);
            String shown = product.isFluid() ? Math.round(amount) + " mB " : (amount % 1 == 0 ? String.valueOf((int) amount) : String.format(Locale.ROOT, "%.2f", amount)) + "x ";
            lines.add(Compat.tr("tooltip.ergon.makes", Compat.text(shown).append(product.name()).withStyle(ChatFormatting.WHITE), seconds(core.ticks(1))).withStyle(ChatFormatting.GRAY));
            lines.add(Compat.tr("tooltip.ergon.uses", core.energyPerTick(1)).withStyle(ChatFormatting.GRAY));
            lines.add(Compat.tr("tooltip.ergon.reacts", String.format(Locale.ROOT, "%.0f", core.reactorPower(1))).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Compat.tr("tooltip.ergon.protean").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Compat.tr("tooltip.ergon.grade", Compat.text(core.grade()).withStyle(grade(core.grade()), ChatFormatting.BOLD), core.total(), Stat.MAX * Stat.values().length).withStyle(ChatFormatting.GRAY));
        for (Stat s : Stat.values()) {
            int value = core.get(s);
            lines.add(Compat.text("||||||||||".substring(0, value)).withStyle(s.color).append(Compat.text("||||||||||".substring(value)).withStyle(ChatFormatting.DARK_GRAY))
                    .append(Compat.text(" " + value + " ").withStyle(ChatFormatting.WHITE)).append(s.title().withStyle(ChatFormatting.GRAY)));
        }
        if (core.trait() != Trait.NONE) {
            lines.add(core.trait().title().withStyle(ChatFormatting.GOLD));
            lines.add(Compat.text(" ").append(core.trait().description()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static ChatFormatting grade(String grade) {
        return switch (grade) {
            case "S" -> ChatFormatting.GOLD;
            case "A" -> ChatFormatting.LIGHT_PURPLE;
            case "B" -> ChatFormatting.AQUA;
            case "C" -> ChatFormatting.GREEN;
            case "D" -> ChatFormatting.WHITE;
            default -> ChatFormatting.GRAY;
        };
    }

    public static String seconds(int ticks) {
        return ticks % 20 == 0 ? ticks / 20 + "s" : String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
    }
}
