package com.thefarawaydev.ergon.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
//#if MC>=12100
//$$ import net.neoforged.neoforge.capabilities.BlockCapability;
//$$ import net.neoforged.neoforge.capabilities.Capabilities;
//#else
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
//#endif
//#if MC<11900
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
//#elseif MC<12100
//$$ import net.minecraftforge.common.capabilities.ForgeCapabilities;
//#endif

/** The item, fluid and energy capabilities, which moved between versions, and how to find them on a neighbour. */
public final class Caps {
    //#if MC>=12100
    //$$ public static final BlockCapability<IItemHandler, Direction> ITEMS = Capabilities.ItemHandler.BLOCK;
    //$$ public static final BlockCapability<IFluidHandler, Direction> FLUIDS = Capabilities.FluidHandler.BLOCK;
    //$$ public static final BlockCapability<IEnergyStorage, Direction> ENERGY = Capabilities.EnergyStorage.BLOCK;
    //#elseif MC>=11900
    //$$ public static final Capability<IItemHandler> ITEMS = ForgeCapabilities.ITEM_HANDLER;
    //$$ public static final Capability<IFluidHandler> FLUIDS = ForgeCapabilities.FLUID_HANDLER;
    //$$ public static final Capability<IEnergyStorage> ENERGY = ForgeCapabilities.ENERGY;
    //#else
    public static final Capability<IItemHandler> ITEMS = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
    public static final Capability<IFluidHandler> FLUIDS = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
    public static final Capability<IEnergyStorage> ENERGY = CapabilityEnergy.ENERGY;
    //#endif

    private Caps() {}

    /** What the block at {@code pos} offers on the given side, or null. */
    @Nullable
    //#if MC>=12100
    //$$ public static <T> T at(BlockCapability<T, Direction> cap, Level level, BlockPos pos, Direction side) {
    //$$     return level.isLoaded(pos) ? level.getCapability(cap, pos, side) : null;
    //#else
    public static <T> T at(Capability<T> cap, Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
        return be == null ? null : be.getCapability(cap, side).resolve().orElse(null);
        //#endif
    }
}
