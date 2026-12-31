package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Product;
import com.thefarawaydev.ergon.pattern.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.List;

/** Turns power into whatever its cores describe. */
public class FabricatorBlockEntity extends MachineBlockEntity {
    public static final int CORE = 0, CATALYST = 1;
    private final Tier tier;
    private int boostedRuns;
    private float boost = 1;
    private CoreData running;
    private int runningCount;

    public FabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.FABRICATOR_BE.get(), pos, state, new Layout(166).energy(9, 17, 10, 52)
                .input(28, 24, Layout.HINT_CORE).input(28, 48, Layout.HINT_CATALYST)
                .outputs(88, 17, 3, 3).tank(151, 17, 16, 52).arrow(54, 35).options(Layout.COMPACT, Layout.EJECT), MachineBlock.tier(state).tankCapacity(), MachineBlock.tier(state).energyCapacity());
        tier = MachineBlock.tier(state);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        if (slot == CATALYST) return stack.getItem() instanceof CatalystItem;
        if (!(stack.getItem() instanceof CoreItem)) return false;
        CoreData core = CoreData.of(stack);
        Pattern pattern = core.pattern();
        return pattern != null && core.product() != null && pattern.tier().level() <= tier.level();
    }

    @Override
    protected int slotLimit(int slot) {
        return slot == CORE ? tier.capacity : 64;
    }

    @Override
    protected boolean isVisible(int slot) {
        return slot == CORE;
    }

    @Override
    protected boolean work(ServerLevel level) {
        ItemStack cores = items.getStackInSlot(CORE);
        CoreData core = cores.isEmpty() ? null : CoreData.of(cores);
        Pattern pattern = core == null ? null : core.pattern();
        Product product = core == null ? null : core.product();
        if (pattern == null || product == null || pattern.tier().level() > tier.level()) {
            progress = 0;
            return false;
        }
        // Swapping cores starts over, and adding more shares the work done so far, so time can't be cheated.
        if (running != null && !running.equals(core)) progress = 0;
        else if (runningCount > 0 && cores.getCount() > runningCount) progress = progress * runningCount / cores.getCount();
        running = core;
        runningCount = cores.getCount();
        if (progress < maxProgress) {
            if (!usePower(core.energyPerTick(cores.getCount()))) return false;
            if (boostedRuns <= 0) {
                boost = 1;
                if (items.getStackInSlot(CATALYST).getItem() instanceof CatalystItem c) {
                    boost = c.speed;
                    boostedRuns = core.runsPerCatalyst();
                    items.extractItem(CATALYST, 1, false);
                }
            }
            maxProgress = core.ticks(tier.speed * boost);
            if (++progress < maxProgress) return true;
        } else if (level.getGameTime() % 20 != 0) {
            return false; // full: look again once a second
        }
        double exact = core.amountPerRun(cores.getCount());
        int amount = (int) exact + (level.random.nextDouble() < exact - (int) exact ? 1 : 0);
        if (level.random.nextDouble() < core.doubleChance()) amount *= 2;
        if (!make(product, Math.max(1, amount))) return false;
        progress = 0;
        if (boostedRuns > 0) boostedRuns--;
        if (level.random.nextDouble() < ErgonConfig.CRYSTAL_CHANCE.get() * cores.getCount() * core.crystalLuck())
            output(new ItemStack(ModContent.CRYSTALS.get(pattern.tier()).get()), false);
        if (on(Layout.COMPACT)) compact(level, false);
        setChanged();
        return true;
    }

    @Override
    public List<Component> status(int progress, int max) {
        ItemStack cores = items.getStackInSlot(CORE);
        CoreData core = cores.isEmpty() ? null : CoreData.of(cores);
        if (core == null || core.product() == null) return List.of();
        double perMinute = core.amountPerRun(cores.getCount()) * (1 + core.doubleChance()) * 1200 / Math.max(1, max == 1 ? core.ticks(tier.speed) : max);
        String amount = String.format(perMinute < 10 ? "%.1f" : "%,.0f", perMinute);
        return List.of(Compat.tr("gui.ergon.per_minute", core.product().isFluid() ? amount + " mB" : amount, core.product().name()),
                Compat.tr("gui.ergon.using", String.format("%,d", core.energyPerTick(cores.getCount()))));
    }

    /** Makes as much as there is room for. False if there was no room at all. */
    private boolean make(Product product, int amount) {
        if (product.isFluid()) return fillTanks(new FluidStack(product.asFluid(), amount), IFluidHandler.FluidAction.EXECUTE) > 0;
        boolean any = false;
        ItemStack one = new ItemStack(product.asItem());
        while (amount > 0) {
            ItemStack batch = one.copy();
            batch.setCount(Math.min(amount, one.getMaxStackSize()));
            int wanted = batch.getCount(), left = output(batch, false).getCount();
            any |= left < wanted;
            if (left > 0) break;
            amount -= wanted;
        }
        return any;
    }

    @Override
    protected void save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("MaxProgress", maxProgress);
        tag.putInt("BoostedRuns", boostedRuns);
        tag.putFloat("Boost", boost);
    }

    @Override
    protected void read(CompoundTag tag) {
        super.read(tag);
        maxProgress = Math.max(1, tag.getInt("MaxProgress"));
        boostedRuns = tag.getInt("BoostedRuns");
        boost = Math.max(1, tag.getFloat("Boost"));
    }
}
