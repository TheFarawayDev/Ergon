package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

//#if MC<12100
import net.minecraftforge.common.ForgeHooks;
//#endif

/**
 * Burns furnace fuel for power. Higher tiers burn faster but get twice as much out of each piece of fuel.
 */
public class DynamoBlockEntity extends GeneratorBlockEntity {
    public static final int FUEL = 0;
    private final Tier tier;

    public DynamoBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DYNAMO_BE.get(), pos, state, new Layout(166).input(80, 46, Layout.NO_HINT).flame(81, 27).energy(120, 17, 16, 52),
                MachineBlock.tier(state).energyCapacity() * 4);
        tier = MachineBlock.tier(state);
    }

    private static int burnTime(ItemStack stack) {
        //#if MC>=12100
        //$$ return stack.getBurnTime(RecipeType.SMELTING);
        //#else
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        //#endif
    }

    private static ItemStack leftover(ItemStack stack) {
        //#if MC>=11900
        //$$ return stack.getCraftingRemainingItem();
        //#else
        return stack.getContainerItem();
        //#endif
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        return burnTime(stack) > 0;
    }

    /** Lets pipes take the empty bucket back out. */
    @Override
    public boolean canExtract(int slot) {
        return burnTime(items.getStackInSlot(slot)) <= 0;
    }

    /** Progress counts down here: it is the burn time left. */
    @Override
    protected boolean work(ServerLevel level) {
        share(level);
        if (progress <= 0) {
            ItemStack fuel = items.getStackInSlot(FUEL);
            int burn = burnTime(fuel) >> tier.ordinal();
            if (burn <= 0 || energy >= maxEnergy) return false;
            ItemStack left = leftover(fuel).copy();
            items.extractItem(FUEL, 1, false);
            if (!left.isEmpty() && items.getStackInSlot(FUEL).isEmpty()) items.setStackInSlot(FUEL, left);
            progress = maxProgress = burn;
        }
        progress--;
        generate((int) Math.round(tier.generation * ErgonConfig.GENERATION.get()));
        return true;
    }

    @Override
    protected void save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("MaxProgress", maxProgress);
    }

    @Override
    protected void read(CompoundTag tag) {
        super.read(tag);
        maxProgress = Math.max(1, tag.getInt("MaxProgress"));
    }
}
