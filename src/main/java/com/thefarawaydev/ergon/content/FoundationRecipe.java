package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.pattern.CoreData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC>=12001
//$$ import net.minecraft.world.item.crafting.CraftingBookCategory;
//#endif
//#if MC>=12100
//$$ import net.minecraft.core.HolderLookup;
//$$ import net.minecraft.world.item.crafting.CraftingInput;
//#elseif MC>=12001
//$$ import net.minecraft.core.RegistryAccess;
//#endif

/** A Blank Core surrounded by eight of a material becomes that material's core. Reads the loaded patterns. */
public class FoundationRecipe extends CustomRecipe {
    //#if MC>=12100
    //$$ public FoundationRecipe(CraftingBookCategory category) {
    //$$     super(category);
    //$$ }
    //#elseif MC>=12001
    //$$ public FoundationRecipe(ResourceLocation id, CraftingBookCategory category) {
    //$$     super(id, category);
    //$$ }
    //#else
    public FoundationRecipe(ResourceLocation id) {
        super(id);
    }
    //#endif

    //#if MC>=12100
    //$$ @Override
    //$$ public boolean matches(CraftingInput grid, Level level) {
    //$$     return find(grid) != null;
    //$$ }
    //$$
    //$$ @Override
    //$$ public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
    //$$     return result(find(grid));
    //$$ }
    //#else
    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return find(grid) != null;
    }

    @Override
    //#if MC>=12001
    //$$ public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
    //#else
    public ItemStack assemble(CraftingContainer grid) {
        //#endif
        return result(find(grid));
    }
    //#endif

    private static ItemStack result(@Nullable Pattern pattern) {
        return pattern == null ? ItemStack.EMPTY : CoreData.of(pattern.id()).toStack();
    }

    @Nullable
    //#if MC>=12100
    //$$ private static Pattern find(CraftingInput grid) {
    //$$     if (grid.width() != 3 || grid.height() != 3) return null;
    //#else
    private static Pattern find(CraftingContainer grid) {
        if (grid.getWidth() != 3 || grid.getHeight() != 3) return null;
        //#endif
        ItemStack middle = grid.getItem(4);
        if (!(middle.getItem() instanceof CoreItem) || !CoreData.of(middle).isBlank()) return null;
        next:
        for (Pattern b : Patterns.all()) {
            if (b.foundation().isEmpty()) continue;
            for (int i = 0; i < 9; i++) if (i != 4 && !b.foundation().contains(grid.getItem(i).getItem())) continue next;
            return b;
        }
        return null;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= 3 && h >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.FOUNDATION.get();
    }
}
