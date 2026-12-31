package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Product;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Reads the form of an offered item or fluid and writes it onto a Protean Core. */
public class ScannerBlockEntity extends MachineBlockEntity {
    public static final int CORE = 0, SAMPLE = 1, TICKS = 200;

    public ScannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SCANNER_BE.get(), pos, state, new Layout(166).energy(9, 17, 10, 52)
                .input(30, 24, Layout.HINT_CORE).input(30, 48, Layout.HINT_SAMPLE)
                .outputs(130, 36, 1, 1).tank(56, 17, 16, 52).arrow(90, 35), 16000, 1_000_000);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        if (slot == SAMPLE) return Product.canScan(stack);
        return stack.getItem() instanceof CoreItem && CoreData.of(stack).patternId().equals(Pattern.PROTEAN);
    }

    @Override
    protected boolean fillable() {
        return true;
    }

    @Override
    protected boolean isVisible(int slot) {
        return slot == SAMPLE;
    }

    @Override
    protected boolean work(ServerLevel level) {
        maxProgress = TICKS;
        ItemStack core = items.getStackInSlot(CORE), sample = items.getStackInSlot(SAMPLE);
        int itemCost = Math.min(ErgonConfig.IMPRINT_COST.get(), sample.getMaxStackSize());
        Product product = null;
        if (!core.isEmpty()) {
            if (!sample.isEmpty() && sample.getCount() >= itemCost && Product.canScan(sample)) product = Product.item(sample.getItem(), 1);
            else if (tanks[0].getFluidAmount() >= ErgonConfig.IMPRINT_FLUID_COST.get() && Product.canScan(tanks[0].getFluid().getFluid())) product = Product.fluid(tanks[0].getFluid().getFluid(), 1);
        }
        ItemStack result = product == null ? ItemStack.EMPTY : CoreData.of(core).withImprint(product).toStack();
        if (result.isEmpty() || product.key().equals(CoreData.of(core).imprint()) || !output(result, true).isEmpty()) {
            progress = 0;
            return false;
        }
        if (!usePower(ErgonConfig.IMPRINT_ENERGY.get())) return false;
        if (++progress < maxProgress) return true;
        progress = 0;
        if (product.isFluid()) tanks[0].drain(ErgonConfig.IMPRINT_FLUID_COST.get(), IFluidHandler.FluidAction.EXECUTE);
        else items.extractItem(SAMPLE, itemCost, false);
        items.extractItem(CORE, 1, false);
        output(result, false);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.5F);
        return true;
    }

    @Override
    protected int fillTanks(FluidStack resource, IFluidHandler.FluidAction action) {
        return Product.canScan(resource.getFluid()) ? super.fillTanks(resource, action) : 0;
    }
}
