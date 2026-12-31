package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.ErgonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/** Makes power, and feeds it to anything next to it that takes FE and to every Ergon machine in range, no cables needed. */
public abstract class GeneratorBlockEntity extends MachineBlockEntity {
    private final List<BlockPos> machines = new ArrayList<>();
    private int age;

    protected GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Layout layout, int maxEnergy) {
        super(type, pos, state, layout, 0, maxEnergy);
    }

    @Override
    protected boolean isGenerator() {
        return true;
    }

    protected void generate(int amount) {
        rate = amount;
        energy = (int) Math.min(maxEnergy, (long) energy + amount);
    }

    protected void share(ServerLevel level) {
        if (age++ % 100 == 0) {
            machines.clear();
            int r = ErgonConfig.DYNAMO_RANGE.get();
            for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-r, -r, -r), worldPosition.offset(r, r, r)))
                if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof MachineBlock && !p.equals(worldPosition)) machines.add(p.immutable());
        }
        if (energy <= 0) return;
        for (BlockPos p : machines) {
            if (energy > 0 && level.isLoaded(p) && level.getBlockEntity(p) instanceof MachineBlockEntity m && !m.isGenerator()) energy -= m.power.receiveEnergy(energy, false);
        }
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            if (energy <= 0 || !level.isLoaded(p) || level.getBlockState(p).getBlock() instanceof MachineBlock) continue;
            IEnergyStorage to = Caps.at(Caps.ENERGY, level, p, d.getOpposite());
            if (to != null && to.canReceive()) energy -= to.receiveEnergy(energy, false);
        }
    }
}
