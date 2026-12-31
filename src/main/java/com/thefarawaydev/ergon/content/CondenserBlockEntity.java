package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Presses a heap of one resource into a Blank Core. The more common the resource, the more it takes. Blocks and nuggets
 * count for what they are worth, so nothing has to be crafted first.
 */
public class CondenserBlockEntity extends MachineBlockEntity {
    public static final int INPUTS = 3, BLANK = 3, RATING = 3;
    private static final int ITEMS_PER_TICK = 16, FLUID_PER_TICK = 1000;
    private long absorbed;
    private ResourceLocation target;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CONDENSER_BE.get(), pos, state, new Layout(166).energy(9, 17, 10, 52)
                .input(28, 17, Layout.HINT_SAMPLE).input(28, 35, Layout.HINT_SAMPLE).input(28, 53, Layout.HINT_SAMPLE).input(86, 53, Layout.HINT_BLANK)
                .outputs(126, 35, 1, 1).tank(52, 17, 16, 52).arrow(82, 30).options(Layout.EJECT, Layout.RESET), 16000, 500_000);
    }

    /** The pattern being condensed, or null while empty. Also known on the client. */
    @Nullable
    public Pattern target() {
        return target == null ? null : Patterns.get(target);
    }

    private void setTarget(@Nullable Pattern pattern) {
        target = pattern == null ? null : pattern.id();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        if (slot == BLANK) return stack.getItem() instanceof CoreItem && CoreData.of(stack).isBlank();
        if (!(level instanceof ServerLevel server)) return !(stack.getItem() instanceof CoreItem); // the server decides
        Compaction.Worth worth = Compaction.worth(server, stack);
        return worth != null && (target == null || worth.pattern().id().equals(target));
    }

    @Override
    protected boolean fillable() {
        return true;
    }

    @Override
    protected int fillTanks(FluidStack resource, IFluidHandler.FluidAction action) {
        Pattern p = Compaction.forFluid(resource.getFluid());
        return p == null || target != null && !p.id().equals(target) ? 0 : super.fillTanks(resource, action);
    }

    @Override
    public void press(int option) {
        if (option != Layout.RESET) {
            super.press(option);
            return;
        }
        absorbed = 0;
        setTarget(null);
    }

    @Override
    public boolean timed() {
        return false;
    }

    @Override
    protected boolean work(ServerLevel level) {
        boolean busy = absorb(level);
        Pattern pattern = target();
        if (pattern == null) {
            progress = 0;
            maxProgress = 1;
            return false;
        }
        long cost = Compaction.cost(pattern);
        maxProgress = Compaction.units(pattern);
        progress = (int) Math.min(maxProgress, absorbed * maxProgress / cost);
        if (absorbed < cost || items.getStackInSlot(BLANK).isEmpty()) return busy;
        ItemStack core = CoreData.of(pattern.id()).withAll(RATING).toStack();
        if (!output(core, true).isEmpty()) return busy;
        output(core, false);
        items.extractItem(BLANK, 1, false);
        absorbed -= cost;
        if (absorbed <= 0) setTarget(null);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.5F, 1.8F);
        return true;
    }

    /** Takes in more of the resource, but never more than the core needs. */
    private boolean absorb(ServerLevel level) {
        Pattern pattern = target();
        if (target != null && pattern == null) press(Layout.RESET); // the pattern was removed
        if (pattern != null && absorbed >= Compaction.cost(pattern)) return false;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            Compaction.Worth worth = stack.isEmpty() ? null : Compaction.worth(level, stack);
            if (worth == null || pattern != null && !worth.pattern().id().equals(pattern.id())) continue;
            if (!usePower(ErgonConfig.CONDENSE_ENERGY.get())) return false;
            if (pattern == null) setTarget(worth.pattern());
            long missing = Compaction.cost(worth.pattern()) - absorbed;
            int take = (int) Math.min(Math.min(ITEMS_PER_TICK, stack.getCount()), (missing + worth.points() - 1) / worth.points());
            items.extractItem(i, take, false);
            absorbed += take * worth.points();
            return true;
        }
        Pattern wet = tanks[0].isEmpty() ? null : Compaction.forFluid(tanks[0].getFluid().getFluid());
        if (wet == null || pattern != null && !wet.id().equals(pattern.id()) || !usePower(ErgonConfig.CONDENSE_ENERGY.get())) return false;
        if (pattern == null) setTarget(wet);
        absorbed += tanks[0].drain((int) Math.min(FLUID_PER_TICK, Compaction.cost(wet) - absorbed), IFluidHandler.FluidAction.EXECUTE).getAmount();
        return true;
    }

    @Override
    public List<Component> status(int progress, int max) {
        Pattern pattern = target();
        if (pattern == null) return List.of();
        String unit = pattern.product() != null && pattern.product().isFluid() ? "%,d / %,d mB" : "%,d / %,d";
        int each = pattern.product() != null && pattern.product().isFluid() ? 250 : 1;
        return List.of(pattern.name(), Compat.text(String.format(unit, (long) progress * each, (long) max * each)));
    }

    @Override
    protected void save(CompoundTag tag) {
        super.save(tag);
        tag.putLong("Absorbed", absorbed);
        if (target != null) tag.putString("Target", target.toString());
    }

    @Override
    protected void read(CompoundTag tag) {
        super.read(tag);
        absorbed = tag.getLong("Absorbed");
        target = tag.contains("Target") ? ResourceLocation.tryParse(tag.getString("Target")) : null;
    }
}
