package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
//#if MC>=12100
//$$ import net.minecraft.core.HolderLookup;
//#else
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
//#endif

/** Shared base of every Ergon machine: inventory, tanks, power, progress, saving and automation. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public final Layout layout;
    public final Slots items;
    public final FluidTank[] tanks;
    /** What pipes and hoppers see: they can fill input slots and empty output slots. */
    public final IItemHandler automation = new Automation();
    public final IFluidHandler fluids = new Fluids();
    public final IEnergyStorage power = new Power();
    public final int maxEnergy;
    public int energy;
    public int progress;
    public int maxProgress = 1;
    /** One bit per switch, see {@link Layout#COMPACT} and friends. */
    public int options;
    /** Power made (positive) or used (negative) in the last tick. */
    public int rate;
    private int idle = 19;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Layout layout, int tankCapacity, int maxEnergy) {
        super(type, pos, state);
        this.layout = layout;
        this.maxEnergy = maxEnergy;
        this.items = new Slots(layout.slots.size());
        this.tanks = new FluidTank[layout.tanks.size()];
        for (int i = 0; i < tanks.length; i++) {
            tanks[i] = new FluidTank(tankCapacity) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                }
            };
        }
    }

    /** One tick of work. Returns whether the machine is running, which lights it up. */
    protected abstract boolean work(ServerLevel level);

    public final void serverTick(ServerLevel level) {
        int before = energy;
        rate = 0;
        if (on(Layout.EJECT) && level.getGameTime() % 10 == 0) eject(level);
        if (work(level)) {
            idle = 0;
            setLit(true);
        } else if (++idle == 20) { // a short pause, e.g. for power, shouldn't make it flicker
            setLit(false);
        }
        if ((before != energy || idle == 0) && level.getGameTime() % 100 == 0) setChanged();
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (state.hasProperty(MachineBlock.LIT) && state.getValue(MachineBlock.LIT) != lit) level.setBlock(worldPosition, state.setValue(MachineBlock.LIT, lit), 2);
    }

    /** Takes this much power, or nothing if there isn't enough. */
    protected boolean usePower(int amount) {
        if (energy < amount) return false;
        energy -= amount;
        rate = -amount;
        return true;
    }

    public boolean on(int option) {
        return (options >> option & 1) != 0;
    }

    /** A player pressed one of the title bar buttons. */
    public void press(int option) {
        if (!layout.options.contains(option)) return;
        options ^= 1 << option;
        setChanged();
    }

    /** Lines shown when pointing at the progress arrow or info mark. Runs on the client. */
    public List<Component> status(int progress, int max) {
        return List.of();
    }

    /** Whether progress counts ticks, so that the time left can be shown. */
    public boolean timed() {
        return true;
    }

    /** Whether this slot holds finished goods, which get compacted and ejected. */
    protected boolean stores(int slot) {
        return isOutput(slot);
    }

    /** Packs stored goods into blocks where that can be undone again. {@code all} also packs what is already a block. */
    protected boolean compact(ServerLevel level, boolean all) {
        boolean any = false;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty() || !stores(i) || !all && Compaction.isFinished(stack)) continue;
            Compaction.Step step = Compaction.up(level, stack.getItem());
            if (step == null || Compat.hasExtraData(stack)) continue;
            int have = 0;
            for (int j = 0; j < items.getSlots(); j++) if (stores(j) && plain(j, step.from())) have += items.getStackInSlot(j).getCount();
            for (int n = have / step.count(); n > 0; n--) {
                take(step.from(), step.count());
                if (!output(new ItemStack(step.to()), false).isEmpty()) { // no room after all
                    output(new ItemStack(step.from(), step.count()), false);
                    break;
                }
                any = true;
            }
        }
        return any;
    }

    private boolean plain(int slot, Item item) {
        ItemStack s = items.getStackInSlot(slot);
        return s.is(item) && !Compat.hasExtraData(s);
    }

    private void take(Item item, int count) {
        for (int j = items.getSlots() - 1; j >= 0 && count > 0; j--)
            if (stores(j) && plain(j, item)) count -= items.extractItem(j, count, false).getCount();
    }

    /** Pushes finished goods and fluids into whatever is next to the machine. */
    public void eject(ServerLevel level) {
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            IItemHandler to = Caps.at(Caps.ITEMS, level, p, d.getOpposite());
            if (to != null) {
                for (int i = 0; i < items.getSlots(); i++) {
                    ItemStack stack = items.getStackInSlot(i);
                    if (stack.isEmpty() || !stores(i)) continue;
                    int left = ItemHandlerHelper.insertItemStacked(to, stack.copy(), false).getCount();
                    if (left < stack.getCount()) items.extractItem(i, stack.getCount() - left, false);
                }
            }
            if (tanks.length == 0 || fillable() && !(this instanceof CollectorBlockEntity)) continue;
            IFluidHandler drain = Caps.at(Caps.FLUIDS, level, p, d.getOpposite());
            for (FluidTank tank : tanks) {
                if (drain == null || tank.isEmpty()) continue;
                int moved = drain.fill(tank.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
                if (moved > 0) tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    protected boolean isGenerator() {
        return false;
    }

    /** Whether pipes may take from this slot. */
    public boolean canExtract(int slot) {
        return isOutput(slot);
    }

    /** Whether an input slot takes this item. */
    public abstract boolean accepts(int slot, ItemStack stack);

    protected int slotLimit(int slot) {
        return 64;
    }

    /** Whether pipes may fill the tanks. */
    protected boolean fillable() {
        return false;
    }

    /** Whether changing this slot changes how the block looks. */
    protected boolean isVisible(int slot) {
        return false;
    }

    public boolean isOutput(int slot) {
        return layout.slots.get(slot).output();
    }

    /** Adds to the output slots; returns what didn't fit. */
    protected ItemStack output(ItemStack stack, boolean simulate) {
        items.internal = true;
        try {
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < items.getSlots() && !stack.isEmpty(); i++) {
                    if (stores(i) && items.getStackInSlot(i).isEmpty() == (pass == 1)) stack = items.insertItem(i, stack, simulate);
                }
            }
            return stack;
        } finally {
            items.internal = false;
        }
    }

    public void dropContents() {
        for (int i = 0; i < items.getSlots(); i++)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
    }

    // ---- menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this);
    }

    // ---- saving

    protected void save(CompoundTag tag) {
        tag.putInt("Progress", progress);
        tag.putInt("Energy", energy);
        tag.putInt("Options", options);
    }

    protected void read(CompoundTag tag) {
        progress = tag.getInt("Progress");
        energy = Math.min(maxEnergy, tag.getInt("Energy"));
        options = tag.getInt("Options");
    }

    //#if MC>=12100
    //$$ @Override
    //$$ protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    //$$     super.saveAdditional(tag, registries);
    //$$     tag.put("Items", items.serializeNBT(registries));
    //$$     for (int i = 0; i < tanks.length; i++) tag.put("Tank" + i, tanks[i].writeToNBT(registries, new CompoundTag()));
    //$$     save(tag);
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    //$$     super.loadAdditional(tag, registries);
    //$$     items.deserializeNBT(registries, tag.getCompound("Items"));
    //$$     for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(registries, tag.getCompound("Tank" + i));
    //$$     read(tag);
    //$$ }
    //$$
    //$$ @Override
    //$$ public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    //$$     return saveWithoutMetadata(registries);
    //$$ }
    //#else
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        for (int i = 0; i < tanks.length; i++) tag.put("Tank" + i, tanks[i].writeToNBT(new CompoundTag()));
        save(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(tag.getCompound("Tank" + i));
        read(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    //#endif

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---- capabilities (1.21 registers these in ModContent)

    //#if MC<12100
    private final LazyOptional<IItemHandler> itemCap = LazyOptional.of(() -> automation);
    private final LazyOptional<IFluidHandler> fluidCap = LazyOptional.of(() -> fluids);
    private final LazyOptional<IEnergyStorage> powerCap = LazyOptional.of(() -> power);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (!isRemoved()) {
            if (cap == Caps.ITEMS) return itemCap.cast();
            if (cap == Caps.FLUIDS && tanks.length > 0) return fluidCap.cast();
            if (cap == Caps.ENERGY && maxEnergy > 0) return powerCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCap.invalidate();
        fluidCap.invalidate();
        powerCap.invalidate();
    }
    //#endif

    /** The machine's own inventory. Only the machine itself may put things in output slots. */
    public class Slots extends ItemStackHandler {
        private boolean internal;

        Slots(int size) {
            super(size);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return internal || !isOutput(slot) && accepts(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide && isVisible(slot)) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }

        @Override
        public void deserializeNBT(
                //#if MC>=12100
                //$$ HolderLookup.Provider registries,
                //#endif
                CompoundTag nbt) {
            int size = stacks.size();
            nbt = nbt.copy();
            nbt.putInt("Size", size); // keep our slot count even if an update changes it
            //#if MC>=12100
            //$$ super.deserializeNBT(registries, nbt);
            //#else
            super.deserializeNBT(nbt);
            //#endif
        }
    }

    private class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            return canExtract(slot) ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    }

    /** Machines only take power in; dynamos only give it out. */
    private class Power implements IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            int taken = canReceive() ? Math.max(0, Math.min(max, maxEnergy - energy)) : 0;
            if (!simulate) energy += taken;
            return taken;
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            int given = canExtract() ? Math.max(0, Math.min(max, energy)) : 0;
            if (!simulate) energy -= given;
            return given;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return maxEnergy;
        }

        @Override
        public boolean canExtract() {
            return isGenerator();
        }

        @Override
        public boolean canReceive() {
            return !isGenerator() && maxEnergy > 0;
        }
    }

    private class Fluids implements IFluidHandler {
        @Override
        public int getTanks() {
            return tanks.length;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tanks[tank].getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tanks[tank].getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return fillable();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillable() ? fillTanks(resource, action) : 0;
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            for (FluidTank t : tanks) {
                FluidStack out = t.drain(resource, action);
                if (!out.isEmpty()) return out;
            }
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int max, FluidAction action) {
            for (FluidTank t : tanks) {
                FluidStack out = t.drain(max, action);
                if (!out.isEmpty()) return out;
            }
            return FluidStack.EMPTY;
        }
    }

    /** Fills the tank already holding this fluid, or else the first empty one. */
    protected int fillTanks(FluidStack resource, IFluidHandler.FluidAction action) {
        if (resource.isEmpty()) return 0;
        for (FluidTank t : tanks) if (!t.isEmpty() && sameFluid(t.getFluid(), resource)) return t.fill(resource, action);
        for (FluidTank t : tanks) if (t.isEmpty()) return t.fill(resource, action);
        return 0;
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        //#if MC>=12100
        //$$ return FluidStack.isSameFluidSameComponents(a, b);
        //#else
        return a.isFluidEqual(b);
        //#endif
    }
}
