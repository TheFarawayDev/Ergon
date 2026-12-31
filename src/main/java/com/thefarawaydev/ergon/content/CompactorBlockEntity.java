package com.thefarawaydev.ergon.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Packs items into blocks, or unpacks blocks into items, for anything that converts both ways. */
public class CompactorBlockEntity extends MachineBlockEntity {
    private static final int INPUTS = 9, ENERGY = 40;

    public CompactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.COMPACTOR_BE.get(), pos, state, new Layout(166).energy(9, 17, 10, 52)
                .grid(28, 17, 3, 3, false).outputs(116, 17, 3, 3).arrow(87, 35).options(Layout.UNPACK, Layout.EJECT), 0, 40_000);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        return !(level instanceof ServerLevel server) || step(server, stack) != null;
    }

    private Compaction.Step step(ServerLevel level, ItemStack stack) {
        if (com.thefarawaydev.ergon.Compat.hasExtraData(stack)) return null;
        return on(Layout.UNPACK) ? Compaction.down(level, stack.getItem()) : Compaction.up(level, stack.getItem());
    }

    @Override
    public boolean timed() {
        return false;
    }

    /** One conversion per tick. */
    @Override
    protected boolean work(ServerLevel level) {
        progress = 0;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            Compaction.Step step = stack.isEmpty() ? null : step(level, stack);
            if (step == null) continue;
            ItemStack result = on(Layout.UNPACK) ? new ItemStack(step.from(), step.count()) : new ItemStack(step.to());
            int need = on(Layout.UNPACK) ? 1 : step.count(), have = 0;
            for (int j = 0; j < INPUTS; j++) if (items.getStackInSlot(j).is(stack.getItem())) have += items.getStackInSlot(j).getCount();
            if (have < need || !output(result, true).isEmpty()) continue;
            if (!usePower(ENERGY)) return false;
            var item = stack.getItem();
            for (int j = INPUTS - 1; j >= 0 && need > 0; j--) if (items.getStackInSlot(j).is(item)) need -= items.extractItem(j, need, false).getCount();
            output(result, false);
            progress = maxProgress;
            return true;
        }
        return false;
    }
}
