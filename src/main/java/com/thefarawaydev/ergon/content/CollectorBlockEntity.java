package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.ErgonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/** Gathers items and fluids from every fabricator nearby. Needs no power. */
public class CollectorBlockEntity extends MachineBlockEntity {
    private final List<BlockPos> fabricators = new ArrayList<>();
    private int age;

    public CollectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.COLLECTOR_BE.get(), pos, state, new Layout(188).grid(8, 18, 9, 3, false)
                .tank(8, 76, 37, 14).tank(49, 76, 37, 14).tank(90, 76, 37, 14).tank(131, 76, 37, 14).options(Layout.COMPACT, Layout.EJECT), 32000, 0);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        return true;
    }

    @Override
    protected boolean stores(int slot) {
        return true;
    }

    @Override
    public boolean canExtract(int slot) {
        return true;
    }

    @Override
    protected boolean fillable() {
        return true;
    }

    @Override
    protected boolean work(ServerLevel level) {
        if (age % 100 == 0) findFabricators(level);
        if (age++ % 10 != 0) return false;
        boolean moved = false;
        for (BlockPos p : fabricators) {
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof FabricatorBlockEntity f) moved |= collect(f);
        }
        if (on(Layout.COMPACT)) moved |= compact(level, false);
        return moved;
    }

    private void findFabricators(ServerLevel level) {
        fabricators.clear();
        int r = ErgonConfig.COLLECTOR_RANGE.get();
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-r, -2, -r), worldPosition.offset(r, 2, r))) {
            if (!level.isLoaded(p)) continue;
            BlockEntity be = level.getBlockState(p).hasBlockEntity() ? level.getBlockEntity(p) : null;
            if (be instanceof FabricatorBlockEntity) fabricators.add(p.immutable());
        }
    }

    private boolean collect(FabricatorBlockEntity from) {
        boolean any = false;
        for (int i = 0; i < from.items.getSlots(); i++) {
            ItemStack stack = from.items.getStackInSlot(i);
            if (!from.isOutput(i) || stack.isEmpty()) continue;
            int left = ItemHandlerHelper.insertItemStacked(items, stack.copy(), false).getCount();
            if (left == stack.getCount()) continue;
            from.items.extractItem(i, stack.getCount() - left, false);
            any = true;
        }
        FluidTank tank = from.tanks[0];
        if (tank.isEmpty()) return any;
        FluidStack offer = tank.getFluid().copy();
        int moved = fillTanks(offer, IFluidHandler.FluidAction.EXECUTE);
        if (moved > 0) tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
        return any || moved > 0;
    }
}
