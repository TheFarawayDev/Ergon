package com.thefarawaydev.ergon.menu;

import com.thefarawaydev.ergon.content.Layout;
import com.thefarawaydev.ergon.content.MachineBlockEntity;
import com.thefarawaydev.ergon.content.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.SlotItemHandler;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** One menu for every machine; the machine's {@link Layout} says where things go. */
public class MachineMenu extends AbstractContainerMenu {
    public final MachineBlockEntity machine;
    private final int machineSlots;
    /** Values mirrored to the client while the screen is open. */
    private final int[] synced;

    public MachineMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, onClient(inv.player.level, buf.readBlockPos(), Block.stateById(buf.readVarInt())));
    }

    /** What {@link #onClient} needs to find the machine again. */
    public static void write(FriendlyByteBuf buf, MachineBlockEntity machine) {
        buf.writeBlockPos(machine.getBlockPos());
        buf.writeVarInt(Block.getId(machine.getBlockState()));
    }

    /** The screen can arrive before the machine itself does, or just after it is broken. A stand-in then keeps the player connected. */
    private static MachineBlockEntity onClient(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.getBlockState().is(state.getBlock())) return machine;
        MachineBlockEntity standIn = (MachineBlockEntity) ((EntityBlock) state.getBlock()).newBlockEntity(pos, state);
        standIn.setLevel(level);
        return standIn;
    }

    public MachineMenu(int id, Inventory inv, MachineBlockEntity machine) {
        super(ModContent.MENU.get(), id);
        this.machine = machine;
        Layout layout = machine.layout;
        machineSlots = layout.slots.size();
        for (int i = 0; i < machineSlots; i++) addSlot(new SlotItemHandler(machine.items, i, layout.slots.get(i).x(), layout.slots.get(i).y()));
        int top = layout.height - 82;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, top + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, top + 58));

        boolean server = !inv.player.level.isClientSide;
        synced = new int[5 + machine.tanks.length * 2];
        sync(0, server, () -> machine.progress);
        sync(1, server, () -> machine.maxProgress);
        sync(2, server, () -> machine.energy);
        sync(3, server, () -> machine.options);
        sync(4, server, () -> machine.rate);
        for (int t = 0; t < machine.tanks.length; t++) {
            int tank = t;
            sync(5 + t * 2, server, () -> Registry.FLUID.getId(machine.tanks[tank].getFluid().getFluid()));
            sync(6 + t * 2, server, () -> machine.tanks[tank].getFluidAmount());
        }
    }

    /** Menu values travel as 16-bit numbers, so each one is sent in two halves. */
    private void sync(int index, boolean server, IntSupplier source) {
        half(() -> (server ? source.getAsInt() : synced[index]) & 0xFFFF, v -> synced[index] = synced[index] & 0xFFFF0000 | v & 0xFFFF);
        half(() -> (server ? source.getAsInt() : synced[index]) >>> 16, v -> synced[index] = synced[index] & 0xFFFF | v << 16);
    }

    private void half(IntSupplier get, IntConsumer set) {
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return get.getAsInt();
            }

            @Override
            public void set(int value) {
                set.accept(value);
            }
        });
    }

    public int progress() {
        return synced[0];
    }

    public int maxProgress() {
        return Math.max(1, synced[1]);
    }

    public int energy() {
        return synced[2];
    }

    public boolean on(int option) {
        return (synced[3] >> option & 1) != 0;
    }

    /** FE per tick: positive when making power, negative when using it. */
    public int rate() {
        return synced[4];
    }

    @Override
    public boolean clickMenuButton(Player player, int option) {
        machine.press(option);
        return true;
    }

    public Fluid fluid(int tank) {
        return Registry.FLUID.byId(synced[5 + tank * 2]);
    }

    public int fluidAmount(int tank) {
        return synced[6 + tank * 2];
    }

    @Override
    public boolean stillValid(Player player) {
        return !machine.isRemoved() && player.distanceToSqr(machine.getBlockPos().getX() + 0.5, machine.getBlockPos().getY() + 0.5, machine.getBlockPos().getZ() + 0.5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!insert(stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    /** Goes through the machine's own rules, so slot limits such as "one core" hold for shift-clicks too. */
    private boolean insert(ItemStack stack) {
        int start = stack.getCount();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < machineSlots && !stack.isEmpty(); i++) {
                if (machine.items.getStackInSlot(i).isEmpty() != (pass == 1)) continue;
                stack.setCount(machine.items.insertItem(i, stack.copy(), false).getCount());
            }
        }
        return stack.getCount() < start;
    }
}
