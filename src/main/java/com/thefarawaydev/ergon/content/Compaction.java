package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.pattern.Product;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which items pack into which blocks, read from the crafting recipes of whatever mods are installed. Only pairs that
 * convert both ways without loss count, so nothing can be made or destroyed by going back and forth.
 */
public final class Compaction {
    /** {@code count} of {@code from} make one {@code to}, and the other way round. */
    public record Step(Item from, int count, Item to) {}

    /** What an item is worth to the Core Condenser, in points: {@link #POINTS} for one of the pattern's product. */
    public record Worth(Pattern pattern, long points) {}

    /** Divisible by 4 and 9, so that nuggets and blocks come out even. */
    public static final int POINTS = 36;

    private static Map<Item, Step> up, down;
    private static Map<Item, Worth> worth;

    private Compaction() {}

    /** Recipes, tags or patterns changed: work it all out again when next needed. */
    public static void reset() {
        up = null;
        worth = null;
    }

    @Nullable
    public static Step up(ServerLevel level, Item item) {
        if (up == null) build(level);
        return up.get(item);
    }

    @Nullable
    public static Step down(ServerLevel level, Item item) {
        if (up == null) build(level);
        return down.get(item);
    }

    /** Storage blocks and the like, which machines don't pack any further on their own. */
    static boolean isFinished(ItemStack stack) {
        return stack.is(Compat.itemTag(Compat.id("fully_compacted")));
    }

    private static void build(ServerLevel level) {
        Map<Item, Set<Step>> packs = new HashMap<>();
        Map<Item, Set<Step>> unpacks = new HashMap<>();
        for (var entry : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                //#if MC>=12100
                //$$ var recipe = entry.value();
                //#else
                var recipe = entry;
                //#endif
                if (recipe.isSpecial()) continue;
                List<Ingredient> in = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
                if (in.size() != 1 && in.size() != 4 && in.size() != 9) continue;
                //#if MC>=12001
                //$$ ItemStack out = recipe.getResultItem(level.registryAccess());
                //#else
                ItemStack out = recipe.getResultItem();
                //#endif
                if (out.isEmpty() || Compat.hasExtraData(out)) continue;
                int count = in.size() == 1 ? out.getCount() : in.size();
                if (count != 4 && count != 9 || in.size() > 1 && out.getCount() != 1) continue;
                for (ItemStack option : in.get(0).getItems()) {
                    if (option.getItem() == out.getItem() || !in.stream().allMatch(i -> i.test(option))) continue;
                    if (in.size() == 1) unpacks.computeIfAbsent(option.getItem(), k -> new HashSet<>()).add(new Step(out.getItem(), count, option.getItem()));
                    else packs.computeIfAbsent(option.getItem(), k -> new HashSet<>()).add(new Step(option.getItem(), count, out.getItem()));
                }
            } catch (RuntimeException e) {
                // Another mod's recipe that can't be read from here; it just isn't used for packing.
            }
        }
        Map<Item, Step> newUp = new HashMap<>(), newDown = new HashMap<>();
        packs.forEach((item, steps) -> steps.stream().filter(s -> unpacks.getOrDefault(s.to(), Set.of()).contains(s))
                .min((a, b) -> a.count() != b.count() ? b.count() - a.count() : Compat.idOf(a.to()).toString().compareTo(Compat.idOf(b.to()).toString()))
                .ifPresent(s -> {
                    newUp.put(item, s);
                    newDown.putIfAbsent(s.to(), s);
                }));
        down = newDown;
        up = newUp;
    }

    /** What the condenser can do with this item, or null if no pattern wants it. */
    @Nullable
    static Worth worth(ServerLevel level, ItemStack stack) {
        if (worth == null) price(level);
        return Compat.hasExtraData(stack) ? null : worth.get(stack.getItem());
    }

    @Nullable
    static Pattern forFluid(Fluid fluid) {
        ResourceLocation id = Compat.idOf(Product.source(fluid));
        for (Pattern p : Patterns.all()) if (p.condense() > 0 && p.product() != null && p.product().isFluid() && p.product().id().equals(id)) return p;
        return null;
    }

    private static void price(ServerLevel level) {
        Map<Item, Worth> out = new HashMap<>();
        List<Pattern> makers = Patterns.all().stream().filter(p -> p.condense() > 0 && p.product() != null && !p.product().isFluid()).toList();
        for (Pattern p : makers) out.putIfAbsent(p.product().asItem(), new Worth(p, POINTS));
        for (Pattern p : makers) { // the same ingot, gem or dust from another mod counts too
            new ItemStack(p.product().asItem()).getTags().filter(t -> t.location().getPath().matches("(ingots|gems|dusts)/.+"))
                    .forEach(t -> Registry.ITEM.getTagOrEmpty(t).forEach(h -> out.putIfAbsent(h.value(), new Worth(p, POINTS))));
        }
        for (Map.Entry<Item, Worth> e : List.copyOf(out.entrySet())) {
            Step smaller = down(level, e.getKey());
            if (smaller != null && POINTS % smaller.count() == 0) out.putIfAbsent(smaller.from(), new Worth(e.getValue().pattern(), POINTS / smaller.count()));
            long points = POINTS;
            Step bigger = up(level, e.getKey());
            for (int i = 0; i < 5 && bigger != null; i++) { // blocks, and blocks of blocks
                points *= bigger.count();
                out.putIfAbsent(bigger.to(), new Worth(e.getValue().pattern(), points));
                bigger = up(level, bigger.to());
            }
        }
        worth = out;
    }

    /** Points a pattern costs in the condenser. */
    static long cost(Pattern p) {
        return (long) units(p) * (p.product() != null && p.product().isFluid() ? 250 : POINTS);
    }

    /** The same as shown to players: items, or quarter buckets. */
    public static int units(Pattern p) {
        return (int) Math.max(1, Math.round(p.condense() * ErgonConfig.CONDENSE_COST.get()));
    }
}
