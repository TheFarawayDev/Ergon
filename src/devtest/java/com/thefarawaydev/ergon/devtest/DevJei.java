package com.thefarawaydev.ergon.devtest;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.Ergon;
import com.thefarawaydev.ergon.pattern.Pattern;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Opens Ergon's recipe pages so they can be photographed. */
@JeiPlugin
public class DevJei implements IModPlugin {
    static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return Compat.id("devtest");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime r) {
        runtime = r;
    }

    static boolean show(String page) {
        if (runtime == null) return false;
        runtime.getRecipesGui().showTypes(List.of(RecipeType.create(Ergon.MODID, page, Pattern.class)));
        return true;
    }
}
