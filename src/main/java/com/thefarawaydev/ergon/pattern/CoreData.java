package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.content.ModContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * One core: its pattern, what the scanner wrote on it (Protean Cores only), six stats and at most one trait.
 *
 * @param stats four bits per {@link Stat}; read it with {@link #get}
 */
public record CoreData(ResourceLocation patternId, @Nullable String imprint, int stats, Trait trait) {
    private static final int ALL_ONES = pack(1);
    public static final CoreData BLANK = of(Pattern.BLANK);

    private static int pack(int value) {
        int out = 0;
        for (Stat s : Stat.values()) out |= value << s.ordinal() * 4;
        return out;
    }

    public static CoreData of(ResourceLocation pattern) {
        return new CoreData(pattern, null, ALL_ONES, Trait.NONE);
    }

    public int get(Stat stat) {
        return stats >> stat.ordinal() * 4 & 15;
    }

    public CoreData with(Stat stat, int value) {
        int shift = stat.ordinal() * 4;
        return new CoreData(patternId, imprint, stats & ~(15 << shift) | Math.max(1, Math.min(Stat.MAX, value)) << shift, trait);
    }

    public CoreData withAll(int value) {
        return new CoreData(patternId, imprint, pack(Math.max(1, Math.min(Stat.MAX, value))), trait);
    }

    public CoreData with(Trait trait) {
        return new CoreData(patternId, imprint, stats, trait);
    }

    public CoreData withImprint(Product product) {
        return new CoreData(patternId, product.key(), stats, trait);
    }

    /** One point better at one stat, or at all of them when {@code stat} is null. */
    public CoreData tuned(@Nullable Stat stat) {
        if (stat != null) return with(stat, get(stat) + 1);
        CoreData out = this;
        for (Stat s : Stat.values()) out = out.tuned(s);
        return out;
    }

    public boolean isPerfect() {
        return stats == pack(Stat.MAX);
    }

    public int total() {
        int sum = 0;
        for (Stat s : Stat.values()) sum += get(s);
        return sum;
    }

    /** E, D, C, B, A or S, from the sum of all stats. */
    public String grade() {
        int t = total();
        return t >= 55 ? "S" : t >= 45 ? "A" : t >= 34 ? "B" : t >= 22 ? "C" : t >= 12 ? "D" : "E";
    }

    // ---- items

    public static CoreData read(CompoundTag tag) {
        ResourceLocation id = tag.contains("Pattern") ? ResourceLocation.tryParse(tag.getString("Pattern")) : null;
        CoreData core = of(id == null ? Pattern.BLANK : id);
        for (Stat s : Stat.values()) core = core.with(s, tag.getInt(s.id));
        return new CoreData(core.patternId, tag.contains("Imprint") ? tag.getString("Imprint") : null, core.stats, Trait.byId(tag.getString("Trait")));
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Pattern", patternId.toString());
        if (imprint != null) tag.putString("Imprint", imprint);
        for (Stat s : Stat.values()) if (get(s) > 1) tag.putInt(s.id, get(s));
        if (trait != Trait.NONE) tag.putString("Trait", trait.id);
        return tag;
    }

    public static CoreData of(ItemStack stack) {
        return read(Compat.tag(stack).getCompound("Core"));
    }

    /** Blank Cores carry no data, so they stack with freshly crafted ones. */
    public ItemStack toStack() {
        ItemStack stack = new ItemStack(ModContent.CORE.get());
        if (!isBlank()) {
            CompoundTag tag = new CompoundTag();
            tag.put("Core", write());
            Compat.setTag(stack, tag);
        }
        return stack;
    }

    public boolean isBlank() {
        return patternId.equals(Pattern.BLANK);
    }

    @Nullable
    public Pattern pattern() {
        return Patterns.get(patternId);
    }

    @Nullable
    public Product product() {
        if (imprint != null) return Product.imprint(imprint);
        Pattern p = pattern();
        return p == null ? null : p.product();
    }

    public Component name() {
        if (imprint != null) {
            Product p = Product.imprint(imprint);
            if (p != null) return Compat.tr("pattern.ergon.imprinted", p.name());
        }
        Pattern p = pattern();
        return p == null ? Compat.tr("pattern.ergon.unknown") : p.name();
    }

    private int tier() {
        Pattern p = pattern();
        return p == null ? 1 : p.tier().level();
    }

    // ---- what the stats do

    /** 1 at a rating of 1, rising evenly to {@code best} at 10. */
    private double scale(Stat stat, double best) {
        return 1 + (best - 1) * (get(stat) - 1) / (Stat.MAX - 1);
    }

    /** Ticks per run. {@code machineSpeed} is the fabricator's speed times any catalyst bonus. */
    public int ticks(double machineSpeed) {
        Pattern p = pattern();
        int base = imprint != null ? ErgonConfig.IMPRINT_TICKS.get() : p == null ? 1200 : p.ticks();
        return Math.max(10, (int) Math.round(base * ErgonConfig.TIME.get() / (scale(Stat.SPEED, 2) * trait.speed * machineSpeed)));
    }

    /** Average amount per run for this many cores, before luck. Fabricators roll for the part after the decimal point. */
    public double amountPerRun(int cores) {
        Product p = product();
        return p == null ? 0 : p.amount() * cores * scale(Stat.OUTPUT, 3) * trait.output * ErgonConfig.YIELD.get();
    }

    /** Chance that a run counts double. */
    public double doubleChance() {
        return (get(Stat.LUCK) - 1) * 0.025 + trait.luck;
    }

    /** Multiplies the chance of growing a crystal. */
    public double crystalLuck() {
        return scale(Stat.LUCK, 4);
    }

    /** Power drawn by this many cores, in FE per tick. */
    public int energyPerTick(int cores) {
        return (int) Math.ceil(ErgonConfig.ENERGY.get() * tier() * tier() * cores * trait.power / scale(Stat.EFFICIENCY, 2));
    }

    /** How many runs one catalyst lasts. */
    public int runsPerCatalyst() {
        return (int) Math.round((8 + (get(Stat.EFFICIENCY) - 1) * 2) * trait.catalysts);
    }

    /** What this many cores give in a Core Reactor, in FE per tick: four times as much with every tier. */
    public double reactorPower(int cores) {
        return product() == null ? 0 : ErgonConfig.REACTOR_POWER.get() * Math.pow(4, tier() - 1) * cores * scale(Stat.POTENCY, 3) * trait.reactor;
    }

    // ---- synthesis

    /**
     * What two cores synthesize into. A pair can merge into any pattern that lists them as parents, as long as the
     * catalyst is strong enough for its tier; otherwise the new core is a copy of one of them, often a little better.
     */
    public static CoreData synthesize(CoreData a, CoreData b, int maxTier, Random random) {
        double stability = (a.get(Stat.STABILITY) + b.get(Stat.STABILITY) - 2) / 18.0; // 0 to 1
        CoreData made = null;
        if (!a.patternId.equals(b.patternId)) {
            List<Pattern> options = Patterns.childrenOf(a.patternId, b.patternId);
            options.removeIf(o -> o.tier().level() > maxTier);
            if (!options.isEmpty()) {
                Pattern pick = options.get(random.nextInt(options.size()));
                if (random.nextDouble() < pick.chance() + stability * 0.15 + a.trait.synthesis + b.trait.synthesis) {
                    made = of(pick.id());
                    for (Stat s : Stat.values()) made = made.with(s, 1 + (a.get(s) + b.get(s)) / 6);
                }
            }
        }
        if (made == null) {
            made = random.nextBoolean() ? a : b;
            for (Stat s : Stat.values()) {
                int x = a.get(s), y = b.get(s), from = random.nextInt(3) == 0 ? Math.min(x, y) : Math.max(x, y);
                made = made.with(s, from + (random.nextDouble() < 0.4 + stability * 0.3 ? 1 : 0));
            }
        }
        return made.with(inherit(a.trait, b.trait, stability, random));
    }

    private static Trait inherit(Trait a, Trait b, double stability, Random random) {
        if (a != Trait.NONE || b != Trait.NONE) {
            Trait from = a == Trait.NONE ? b : b == Trait.NONE || random.nextBoolean() ? a : b;
            if (random.nextDouble() < 0.6 + stability * 0.3) return from;
        }
        return random.nextDouble() < 0.06 + stability * 0.08 ? Trait.values()[1 + random.nextInt(Trait.values().length - 1)] : Trait.NONE;
    }
}
