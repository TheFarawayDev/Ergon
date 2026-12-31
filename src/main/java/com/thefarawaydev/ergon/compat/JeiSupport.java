package com.thefarawaydev.ergon.compat;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.Ergon;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Tier;
import com.thefarawaydev.ergon.client.Gfx;
import com.thefarawaydev.ergon.content.Compaction;
import com.thefarawaydev.ergon.content.CondenserBlockEntity;
import com.thefarawaydev.ergon.content.CoreItem;
import com.thefarawaydev.ergon.content.Layout;
import com.thefarawaydev.ergon.content.ModContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
//#if MC>=12001
//$$ import net.minecraft.client.gui.GuiGraphics;
//#else
import com.mojang.blaze3d.vertex.PoseStack;
//#endif

/**
 * Recipe pages for JEI, and for REI through its JEI bridge (which is what FTB StoneBlock 3 ships).
 * That bridge offers an older JEI API, so only calls found in both are used here.
 */
@JeiPlugin
public class JeiSupport implements IModPlugin {
    private static final RecipeType<Pattern> FABRICATING = RecipeType.create(Ergon.MODID, "fabricating", Pattern.class);
    private static final RecipeType<Pattern> SYNTHESIS = RecipeType.create(Ergon.MODID, "synthesis", Pattern.class);
    private static final RecipeType<Pattern> FOUNDATION = RecipeType.create(Ergon.MODID, "foundation", Pattern.class);
    private static final RecipeType<Pattern> CONDENSING = RecipeType.create(Ergon.MODID, "condensing", Pattern.class);
    private static final Predicate<Pattern> CONDENSED = b -> b.condense() > 0;
    private static final Predicate<Pattern> MAKES = b -> b.product() != null, SYNTHESIZED = b -> b.parentA() != null, FOUNDED = b -> !b.foundation().isEmpty();

    /** Patterns already on show, so ones that arrive after JEI has started can be added without duplicates. */
    private final Set<ResourceLocation> shown = new HashSet<>();

    @Override
    public ResourceLocation getPluginUid() {
        return Compat.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration r) {
        r.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, ModContent.CORE.get(), (stack, context) -> {
            CoreData core = CoreData.of(stack);
            return core.imprint() == null ? core.patternId().toString() : core.patternId() + "/" + core.imprint();
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper gui = r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(
                new Page(FABRICATING, gui, new ItemStack(ModContent.FABRICATORS.get(Tier.PELOS).get()), 110, 30) {
                    @Override
                    void slots(IRecipeLayoutBuilder b, Pattern pattern) {
                        b.addSlot(RecipeIngredientRole.INPUT, 5, 7).addItemStack(core(pattern));
                        var out = b.addSlot(RecipeIngredientRole.OUTPUT, 62, 7);
                        if (pattern.product().isFluid()) out.addFluidStack(pattern.product().asFluid(), pattern.product().amount());
                        else out.addItemStack(new ItemStack(pattern.product().asItem(), Math.min(64, pattern.product().amount())));
                    }

                    @Override
                    void draw(Gfx g, Pattern pattern) {
                        g.slot(5, 7, Layout.NO_HINT);
                        g.arrow(29, 7, 1);
                        g.slot(62, 7, Layout.NO_HINT);
                        g.text(Compat.text(CoreItem.seconds(CoreData.of(pattern.id()).ticks(1))), 83, 11, 0x555555);
                    }
                },
                new Page(SYNTHESIS, gui, new ItemStack(ModContent.SYNTHESIZER.get()), 124, 50) {
                    @Override
                    void slots(IRecipeLayoutBuilder b, Pattern pattern) {
                        b.addSlot(RecipeIngredientRole.INPUT, 5, 7).addItemStack(CoreData.of(pattern.parentA()).toStack());
                        b.addSlot(RecipeIngredientRole.INPUT, 29, 7).addItemStack(CoreData.of(pattern.parentB()).toStack());
                        b.addSlot(RecipeIngredientRole.INPUT, 5, 27).addItemStack(CoreData.BLANK.toStack());
                        b.addSlot(RecipeIngredientRole.INPUT, 29, 27).addItemStacks(catalysts(pattern));
                        b.addSlot(RecipeIngredientRole.OUTPUT, 90, 17).addItemStack(core(pattern));
                    }

                    @Override
                    void draw(Gfx g, Pattern pattern) {
                        g.slot(5, 7, Layout.NO_HINT);
                        g.slot(29, 7, Layout.NO_HINT);
                        g.slot(5, 27, Layout.NO_HINT);
                        g.slot(29, 27, Layout.NO_HINT);
                        g.arrow(56, 17, 1);
                        g.slot(90, 17, Layout.NO_HINT);
                        g.text(Compat.tr("gui.ergon.chance", Math.round(pattern.chance() * 100)), 56, 38, 0x555555);
                    }
                },
                new Page(CONDENSING, gui, new ItemStack(ModContent.CONDENSER.get()), 124, 44) {
                    @Override
                    void slots(IRecipeLayoutBuilder b, Pattern pattern) {
                        var in = b.addSlot(RecipeIngredientRole.INPUT, 5, 7);
                        if (pattern.product().isFluid()) in.addFluidStack(pattern.product().asFluid(), 250L * Compaction.units(pattern));
                        else in.addItemStack(new ItemStack(pattern.product().asItem()));
                        b.addSlot(RecipeIngredientRole.INPUT, 29, 7).addItemStack(CoreData.BLANK.toStack());
                        b.addSlot(RecipeIngredientRole.OUTPUT, 90, 7).addItemStack(CoreData.of(pattern.id()).withAll(CondenserBlockEntity.RATING).toStack());
                    }

                    @Override
                    void draw(Gfx g, Pattern pattern) {
                        g.slot(5, 7, Layout.NO_HINT);
                        g.slot(29, 7, Layout.NO_HINT);
                        g.arrow(56, 7, 1);
                        g.slot(90, 7, Layout.NO_HINT);
                        int units = Compaction.units(pattern);
                        g.text(Compat.text(pattern.product().isFluid() ? String.format("%,d mB", units * 250) : String.format("%,dx", units)), 5, 30, 0x555555);
                    }
                },
                new Page(FOUNDATION, gui, new ItemStack(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE), 116, 60) {
                    @Override
                    void slots(IRecipeLayoutBuilder b, Pattern pattern) {
                        List<ItemStack> material = pattern.foundation().stream().map(ItemStack::new).toList();
                        for (int i = 0; i < 9; i++) {
                            var slot = b.addSlot(RecipeIngredientRole.INPUT, 4 + i % 3 * 18, 4 + i / 3 * 18);
                            if (i == 4) slot.addItemStack(CoreData.BLANK.toStack());
                            else slot.addItemStacks(material);
                        }
                        b.addSlot(RecipeIngredientRole.OUTPUT, 94, 22).addItemStack(core(pattern));
                    }

                    @Override
                    void draw(Gfx g, Pattern pattern) {
                        for (int i = 0; i < 9; i++) g.slot(4 + i % 3 * 18, 4 + i / 3 * 18, Layout.NO_HINT);
                        g.arrow(63, 22, 1);
                        g.slot(94, 22, Layout.NO_HINT);
                    }
                });
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        r.addRecipes(FABRICATING, pick(MAKES));
        r.addRecipes(SYNTHESIS, pick(SYNTHESIZED));
        r.addRecipes(FOUNDATION, pick(FOUNDED));
        r.addRecipes(CONDENSING, pick(CONDENSED));
        Patterns.all().forEach(b -> shown.add(b.id()));
        r.addItemStackInfo(List.of(new ItemStack(ModContent.SCANNER.get()), CoreData.of(Pattern.PROTEAN).toStack()), Compat.tr("info.ergon.scanner"));
        r.addItemStackInfo(new ItemStack(ModContent.COLLECTOR.get()), Compat.tr("info.ergon.collector"));
        r.addItemStackInfo(CoreData.BLANK.toStack(), Compat.tr("info.ergon.blank"));
        List<ItemStack> modules = new ArrayList<>(ModContent.MODULES.values().stream().map(s -> new ItemStack(s.get())).toList());
        modules.add(new ItemStack(ModContent.TUNING_MODULE.get()));
        r.addItemStackInfo(modules, Compat.tr("info.ergon.tuning"));
        r.addItemStackInfo(new ItemStack(ModContent.REACTOR.get()), Compat.tr("info.ergon.reactor"));
        r.addItemStackInfo(new ItemStack(ModContent.CONDENSER.get()), Compat.tr("info.ergon.condenser"));
        r.addItemStackInfo(new ItemStack(ModContent.COMPACTOR.get()), Compat.tr("info.ergon.compactor"));
        r.addItemStackInfo(ModContent.CRYSTALS.values().stream().map(s -> new ItemStack(s.get())).toList(), Compat.tr("info.ergon.crystals"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        for (Supplier<Block> f : ModContent.FABRICATORS.values()) r.addRecipeCatalyst(new ItemStack(f.get()), FABRICATING);
        r.addRecipeCatalyst(new ItemStack(ModContent.SYNTHESIZER.get()), SYNTHESIS);
        r.addRecipeCatalyst(new ItemStack(ModContent.CONDENSER.get()), CONDENSING);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        Patterns.onChange = () -> {
            List<Pattern> late = Patterns.all().stream().filter(b -> shown.add(b.id())).toList();
            if (late.isEmpty()) return;
            runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, late.stream().map(JeiSupport::core).toList());
            runtime.getRecipeManager().addRecipes(FABRICATING, late.stream().filter(MAKES).toList());
            runtime.getRecipeManager().addRecipes(SYNTHESIS, late.stream().filter(SYNTHESIZED).toList());
            runtime.getRecipeManager().addRecipes(FOUNDATION, late.stream().filter(FOUNDED).toList());
            runtime.getRecipeManager().addRecipes(CONDENSING, late.stream().filter(CONDENSED).toList());
        };
    }

    private static List<Pattern> pick(Predicate<Pattern> filter) {
        return Patterns.all().stream().filter(filter).toList();
    }

    private static ItemStack core(Pattern pattern) {
        return CoreData.of(pattern.id()).toStack();
    }

    /** Every catalyst strong enough for this pattern. */
    private static List<ItemStack> catalysts(Pattern pattern) {
        List<ItemStack> out = new ArrayList<>();
        int tier = pattern.tier().level();
        if (tier <= 2) for (Item i : Compat.itemsIn(Compat.id("basic_catalyst"))) out.add(new ItemStack(i, 2));
        if (tier <= 3) out.add(new ItemStack(ModContent.CHARGED_FLUX.get(), 2));
        if (tier <= 4) out.add(new ItemStack(ModContent.LUMINOUS_FLUX.get(), 2));
        out.add(new ItemStack(ModContent.AETHER.get(), 2));
        return out;
    }

    private abstract static class Page implements IRecipeCategory<Pattern> {
        private final RecipeType<Pattern> type;
        private final IDrawable background, icon;

        Page(RecipeType<Pattern> type, IGuiHelper gui, ItemStack icon, int w, int h) {
            this.type = type;
            this.background = gui.createBlankDrawable(w, h);
            this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, icon);
        }

        abstract void slots(IRecipeLayoutBuilder b, Pattern pattern);

        abstract void draw(Gfx g, Pattern pattern);

        @Override
        public RecipeType<Pattern> getRecipeType() {
            return type;
        }

        //#if MC<11900
        @Override
        public ResourceLocation getUid() {
            return type.getUid();
        }

        @Override
        public Class<? extends Pattern> getRecipeClass() {
            return Pattern.class;
        }
        //#endif

        @Override
        public Component getTitle() {
            return Compat.tr("gui.ergon.page." + type.getUid().getPath());
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pattern pattern, IFocusGroup focuses) {
            slots(builder, pattern);
        }

        @Override
        //#if MC>=12001
        //$$ public void draw(Pattern pattern, IRecipeSlotsView view, GuiGraphics g, double mouseX, double mouseY) {
        //#else
        public void draw(Pattern pattern, IRecipeSlotsView view, PoseStack g, double mouseX, double mouseY) {
            //#endif
            draw(new Gfx(g), pattern);
        }
    }
}
