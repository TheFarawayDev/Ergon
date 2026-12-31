package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** An item with a one-line grey hint, taken from {@code <item key>.hint} in the language file. */
public class HintItem extends Item {
    public HintItem(Properties p) {
        super(p);
    }

    protected Component hint() {
        return Compat.tr(getDescriptionId() + ".hint");
    }

    @Override
    //#if MC>=12100
    //$$ public void appendHoverText(ItemStack stack, Item.TooltipContext level, List<Component> lines, TooltipFlag flag) {
    //#else
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        //#endif
        lines.add(hint().copy().withStyle(ChatFormatting.GRAY));
    }
}
