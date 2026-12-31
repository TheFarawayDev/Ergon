package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.CoreData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws power from cores without using them up. Each tier gives four times as much as the one before, so it takes many
 * common cores to match one rare one. Mixing different cores adds a bonus.
 */
public class ReactorBlockEntity extends GeneratorBlockEntity {
    public static final int SLOTS = 9;
    private int age, output;

    public ReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.REACTOR_BE.get(), pos, state, hinted(new Layout(166)).energy(134, 17, 16, 52), 20_000_000);
    }

    private static Layout hinted(Layout layout) {
        for (int i = 0; i < SLOTS; i++) layout.input(44 + i % 3 * 18, 17 + i / 3 * 18, Layout.HINT_CORE);
        return layout.info(106, 34);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        return stack.getItem() instanceof CoreItem && CoreData.of(stack).product() != null;
    }

    @Override
    protected int slotLimit(int slot) {
        return 16;
    }

    @Override
    protected boolean isVisible(int slot) {
        return true;
    }

    /** Cores with different products in here, which is what the bonus counts. */
    private int kinds() {
        Set<ResourceLocation> kinds = new HashSet<>();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            var product = stack.isEmpty() ? null : CoreData.of(stack).product();
            if (product != null) kinds.add(product.id());
        }
        return kinds.size();
    }

    private double bonus() {
        return 1 + Math.max(0, kinds() - 1) * ErgonConfig.REACTOR_VARIETY.get();
    }

    public int output() {
        double sum = 0;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) sum += CoreData.of(stack).reactorPower(stack.getCount());
        }
        return (int) Math.min(100_000_000, Math.round(sum * bonus()));
    }

    @Override
    protected boolean work(ServerLevel level) {
        share(level);
        if (age++ % 10 == 0) output = output();
        if (output <= 0 || energy >= maxEnergy) return false;
        generate(output);
        return true;
    }

    @Override
    public List<Component> status(int progress, int max) {
        return List.of(Compat.tr("gui.ergon.making", String.format("%,d", output())), Compat.tr("gui.ergon.variety", Math.round((bonus() - 1) * 100), kinds()));
    }
}
