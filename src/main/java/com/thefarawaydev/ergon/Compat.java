package com.thefarawaydev.ergon;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
//#if MC<11900
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
//#endif
//#if MC>=12100
//$$ import net.minecraft.core.component.DataComponents;
//$$ import net.minecraft.world.item.component.CustomData;
//#endif

/** Small helpers that hide the differences between Minecraft versions. */
public final class Compat {
    private Compat() {}

    public static ResourceLocation id(String path) {
        return id(Ergon.MODID, path);
    }

    public static ResourceLocation id(String namespace, String path) {
        //#if MC>=12100
        //$$ return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //#else
        return new ResourceLocation(namespace, path);
        //#endif
    }

    public static MutableComponent text(String s) {
        //#if MC>=11900
        //$$ return Component.literal(s);
        //#else
        return new TextComponent(s);
        //#endif
    }

    public static MutableComponent tr(String key, Object... args) {
        //#if MC>=11900
        //$$ return Component.translatable(key, args);
        //#else
        return new TranslatableComponent(key, args);
        //#endif
    }

    /** The stack's custom data. Treat it as read-only. */
    public static CompoundTag tag(ItemStack stack) {
        //#if MC>=12100
        //$$ return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //#else
        CompoundTag t = stack.getTag();
        return t == null ? new CompoundTag() : t;
        //#endif
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        //#if MC>=12100
        //$$ stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        //#else
        stack.setTag(tag);
        //#endif
    }

    public static void setName(ItemStack stack, Component name) {
        //#if MC>=12100
        //$$ stack.set(DataComponents.CUSTOM_NAME, name);
        //#else
        stack.setHoverName(name);
        //#endif
    }

    public static boolean hasName(ItemStack stack) {
        //#if MC>=12100
        //$$ return stack.has(DataComponents.CUSTOM_NAME);
        //#else
        return stack.hasCustomHoverName();
        //#endif
    }

    /** Whether the stack carries anything beyond its item type: contents, energy, enchantments, a name... */
    public static boolean hasExtraData(ItemStack stack) {
        //#if MC>=12100
        //$$ return !stack.isComponentsPatchEmpty();
        //#else
        return stack.hasTag() && !stack.getTag().isEmpty();
        //#endif
    }

    public static ResourceLocation idOf(Item item) {
        return Registry.ITEM.getKey(item);
    }

    public static ResourceLocation idOf(Fluid fluid) {
        return Registry.FLUID.getKey(fluid);
    }

    /** The item with this id, or null if it isn't installed. */
    public static Item item(ResourceLocation id) {
        return Registry.ITEM.getOptional(id).filter(i -> i != Items.AIR).orElse(null);
    }

    public static Fluid fluid(ResourceLocation id) {
        return Registry.FLUID.getOptional(id).filter(f -> f != Fluids.EMPTY).orElse(null);
    }

    public static TagKey<Item> itemTag(ResourceLocation id) {
        return TagKey.create(Registry.ITEM_REGISTRY, id);
    }

    public static TagKey<Fluid> fluidTag(ResourceLocation id) {
        return TagKey.create(Registry.FLUID_REGISTRY, id);
    }

    public static List<Item> itemsIn(ResourceLocation tag) {
        List<Item> out = new ArrayList<>();
        Registry.ITEM.getTagOrEmpty(itemTag(tag)).forEach(h -> out.add(h.value()));
        return out;
    }

    public static List<Fluid> fluidsIn(ResourceLocation tag) {
        List<Fluid> out = new ArrayList<>();
        Registry.FLUID.getTagOrEmpty(fluidTag(tag)).forEach(h -> out.add(h.value()));
        return out;
    }

    public static Component fluidName(Fluid fluid) {
        FluidStack stack = new FluidStack(fluid, 1000);
        //#if MC>=12100
        //$$ return stack.getHoverName();
        //#else
        return stack.getDisplayName();
        //#endif
    }
}
