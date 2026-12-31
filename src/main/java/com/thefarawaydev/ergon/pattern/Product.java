package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.content.CoreItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** What a core makes: an item (amount = count) or a fluid (amount = mB). */
public record Product(boolean isFluid, ResourceLocation id, int amount) {

    public static Product item(Item item, int count) {
        return new Product(false, Compat.idOf(item), count);
    }

    public static Product fluid(Fluid fluid, int mb) {
        return new Product(true, Compat.idOf(source(fluid)), mb);
    }

    public static Fluid source(Fluid fluid) {
        return fluid instanceof FlowingFluid f ? f.getSource() : fluid;
    }

    public Item asItem() {
        Item i = isFluid ? null : Compat.item(id);
        return i == null ? Items.AIR : i;
    }

    public Fluid asFluid() {
        Fluid f = isFluid ? Compat.fluid(id) : null;
        return f == null ? Fluids.EMPTY : f;
    }

    public boolean exists() {
        return isFluid ? asFluid() != Fluids.EMPTY : asItem() != Items.AIR;
    }

    public Component name() {
        return isFluid ? Compat.fluidName(asFluid()) : new ItemStack(asItem()).getHoverName();
    }

    /** Short text form used to remember what a Protean Core was imprinted with. */
    public String key() {
        return (isFluid ? "fluid|" : "item|") + id;
    }

    @Nullable
    public static Product imprint(@Nullable String key) {
        if (key == null) return null;
        int bar = key.indexOf('|');
        ResourceLocation id = bar < 0 ? null : ResourceLocation.tryParse(key.substring(bar + 1));
        if (id == null) return null;
        boolean fluid = key.startsWith("fluid");
        Product p = new Product(fluid, id, fluid ? ErgonConfig.IMPRINT_FLUID_YIELD.get() : 1);
        return p.exists() ? p : null;
    }

    /**
     * Whether the Eidos Scanner accepts this item. Players must own the item to offer it, so anything that gets this far
     * was obtainable; this only refuses creative-only things and items that carry contents or wear.
     */
    public static boolean canScan(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() < 16 || stack.isDamageableItem() || Compat.hasExtraData(stack)) return false;
        if (stack.getItem() instanceof CoreItem || stack.getItem() instanceof SpawnEggItem) return false;
        return !stack.is(Compat.itemTag(Compat.id("scan_denied"))) && notDenied(Compat.idOf(stack.getItem()));
    }

    @SuppressWarnings("deprecation")
    public static boolean canScan(Fluid fluid) {
        if (fluid == Fluids.EMPTY) return false;
        return !source(fluid).is(Compat.fluidTag(Compat.id("scan_denied"))) && notDenied(Compat.idOf(source(fluid)));
    }

    private static boolean notDenied(ResourceLocation id) {
        return !id.getPath().contains("creative") && !ErgonConfig.DENIED.get().contains(id.toString());
    }
}
