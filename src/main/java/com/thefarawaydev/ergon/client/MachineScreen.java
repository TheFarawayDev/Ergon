package com.thefarawaydev.ergon.client;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.content.CoreItem;
import com.thefarawaydev.ergon.content.Layout;
import com.thefarawaydev.ergon.menu.MachineMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
//#if MC>=12001
//$$ import net.minecraft.client.gui.GuiGraphics;
//#else
import com.mojang.blaze3d.vertex.PoseStack;
//#endif

/** One screen for every machine, drawn from its {@link Layout}. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final Layout layout;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        layout = menu.machine.layout;
        imageHeight = layout.height;
        inventoryLabelY = imageHeight - 93;
    }

    //#if MC>=12001
    //$$ @Override
    //$$ protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
    //$$     background(new Gfx(g));
    //$$ }
    //$$
    //$$ @Override
    //$$ public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
    //#if MC<12100
    //$$     renderBackground(g);
    //#endif
    //$$     super.render(g, mouseX, mouseY, partial);
    //$$     renderTooltip(g, mouseX, mouseY);
    //$$     List<Component> lines = hovered(mouseX - leftPos, mouseY - topPos);
    //$$     if (!lines.isEmpty()) g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    //$$ }
    //#else
    @Override
    protected void renderBg(PoseStack g, float partial, int mouseX, int mouseY) {
        background(new Gfx(g));
    }

    @Override
    public void render(PoseStack g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        List<Component> lines = hovered(mouseX - leftPos, mouseY - topPos);
        if (!lines.isEmpty()) renderTooltip(g, lines, Optional.empty(), mouseX, mouseY);
    }
    //#endif

    private static boolean within(Layout.TankAt at, int x, int y) {
        return x >= at.x() && y >= at.y() && x < at.x() + at.w() && y < at.y() + at.h();
    }

    private void background(Gfx g) {
        g.panel(leftPos, topPos, imageWidth, imageHeight);
        for (int i = 0; i < menu.slots.size(); i++) {
            int hint = i < layout.slots.size() && !menu.slots.get(i).hasItem() ? layout.slots.get(i).hint() : Layout.NO_HINT;
            g.slot(leftPos + menu.slots.get(i).x, topPos + menu.slots.get(i).y, hint);
        }
        if (layout.energy != null) g.energy(leftPos + layout.energy.x(), topPos + layout.energy.y(), layout.energy.w(), layout.energy.h(), menu.energy(), menu.machine.maxEnergy);
        if (layout.flameX >= 0) g.flame(leftPos + layout.flameX, topPos + layout.flameY, menu.progress() / (float) menu.maxProgress());
        if (layout.arrowX >= 0) g.arrow(leftPos + layout.arrowX, topPos + layout.arrowY, Math.min(1, menu.progress() / (float) menu.maxProgress()));
        for (int i = 0; i < layout.options.size(); i++) g.option(leftPos + layout.optionX(i), topPos + 3, layout.options.get(i), menu.on(layout.options.get(i)));
        if (layout.infoX >= 0) g.info(leftPos + layout.infoX, topPos + layout.infoY);
        for (int t = 0; t < layout.tanks.size(); t++) {
            Layout.TankAt at = layout.tanks.get(t);
            g.tank(leftPos + at.x(), topPos + at.y(), at.w(), at.h(), menu.fluid(t), menu.fluidAmount(t), menu.machine.tanks[t].getCapacity());
        }
    }

    /** Which title bar button is at this spot, or -1. */
    private int optionAt(int x, int y) {
        for (int i = 0; i < layout.options.size(); i++) if (x >= layout.optionX(i) && x < layout.optionX(i) + 12 && y >= 3 && y < 15) return layout.options.get(i);
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int option = optionAt((int) (x - leftPos), (int) (y - topPos));
        if (option < 0) return super.mouseClicked(x, y, button);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, option);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        return true;
    }

    private List<Component> hovered(int x, int y) {
        int option = optionAt(x, y);
        if (option >= 0) {
            String key = "gui.ergon.option." + option;
            Component hint = Compat.tr(key + ".hint").withStyle(ChatFormatting.GRAY);
            return option == Layout.RESET ? List.of(Compat.tr(key), hint) : List.of(Compat.tr(key).append(": ").append(Compat.tr(menu.on(option) ? "gui.ergon.on" : "gui.ergon.off")
                    .withStyle(menu.on(option) ? ChatFormatting.GREEN : ChatFormatting.RED)), hint);
        }
        if (layout.energy != null && within(layout.energy, x, y)) {
            List<Component> lines = new ArrayList<>(List.of(Compat.tr("gui.ergon.energy"), Compat.text(String.format("%,d / %,d FE", menu.energy(), menu.machine.maxEnergy)).withStyle(ChatFormatting.GRAY)));
            if (menu.rate() != 0) lines.add(Compat.tr(menu.rate() > 0 ? "gui.ergon.making" : "gui.ergon.using", String.format("%,d", Math.abs(menu.rate()))).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        for (int t = 0; t < layout.tanks.size(); t++) {
            Layout.TankAt at = layout.tanks.get(t);
            if (!within(at, x, y)) continue;
            Component amount = Compat.text(menu.fluidAmount(t) + " / " + menu.machine.tanks[t].getCapacity() + " mB").withStyle(ChatFormatting.GRAY);
            return menu.fluidAmount(t) > 0 ? List.of(Compat.fluidName(menu.fluid(t)), amount) : List.of(Compat.tr("gui.ergon.empty_tank"), amount);
        }
        if (layout.infoX >= 0 && x >= layout.infoX && y >= layout.infoY && x < layout.infoX + 12 && y < layout.infoY + 12) return menu.machine.status(menu.progress(), menu.maxProgress());
        if (layout.arrowX >= 0 && x >= layout.arrowX && y >= layout.arrowY && x < layout.arrowX + 24 && y < layout.arrowY + 17) {
            List<Component> lines = new ArrayList<>();
            if (menu.progress() == 0) lines.add(Compat.tr("gui.ergon.waiting"));
            else if (menu.progress() >= menu.maxProgress()) lines.add(Compat.tr("gui.ergon.full"));
            else if (menu.machine.timed()) lines.add(Compat.tr("gui.ergon.remaining", CoreItem.seconds((menu.maxProgress() - menu.progress()) / 20 * 20 + 20)));
            for (Component c : menu.machine.status(menu.progress(), menu.maxProgress())) lines.add(c.copy().withStyle(ChatFormatting.GRAY));
            return lines;
        }
        return List.of();
    }
}
