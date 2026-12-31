package com.thefarawaydev.ergon;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class ErgonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue TIME, YIELD, CRYSTAL_CHANCE, ENERGY, GENERATION, REACTOR_POWER, REACTOR_VARIETY, CONDENSE_COST;
    public static final ForgeConfigSpec.IntValue SYNTHESIS_TICKS, SYNTHESIS_ENERGY, IMPRINT_COST, IMPRINT_FLUID_COST, IMPRINT_ENERGY, IMPRINT_TICKS, IMPRINT_FLUID_YIELD, COLLECTOR_RANGE, DYNAMO_RANGE, CONDENSE_ENERGY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PREFERRED_MODS, DENIED;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("fabrication");
        TIME = b.comment("Multiplies how long every fabricator run takes. 2.0 = twice as slow.").defineInRange("timeMultiplier", 1.0, 0.05, 100.0);
        YIELD = b.comment("Multiplies how much every run makes.").defineInRange("yieldMultiplier", 1.0, 0.1, 64.0);
        CRYSTAL_CHANCE = b.comment("Chance per core, per run, of a fabricator also growing a crystal of that core's tier.").defineInRange("crystalChance", 0.06, 0.0, 1.0);
        b.pop().push("power");
        ENERGY = b.comment("FE per tick for one tier 1 core. Higher tiers use tier x tier times this. 0 = machines need no power.").defineInRange("energyPerCore", 10.0, 0.0, 100000.0);
        GENERATION = b.comment("Multiplies what dynamos generate.").defineInRange("generationMultiplier", 1.0, 0.0, 1000.0);
        DYNAMO_RANGE = b.comment("How far (blocks) a dynamo powers Ergon machines without cables.").defineInRange("dynamoRange", 6, 1, 16);
        REACTOR_POWER = b.comment("FE per tick one tier 1 core gives in a Core Reactor. Every tier gives four times as much as the one before.").defineInRange("reactorPower", 2.0, 0.0, 100000.0);
        REACTOR_VARIETY = b.comment("Bonus for every extra kind of core in a Core Reactor. 0.05 = 5% each.").defineInRange("reactorVariety", 0.05, 0.0, 10.0);
        b.pop().push("condensing");
        CONDENSE_COST = b.comment("Multiplies how much of a resource the Core Condenser needs for a core. By default 2048, 1024, 512, 128 or 32 for tiers 1 to 5.").defineInRange("costMultiplier", 1.0, 0.01, 1000.0);
        CONDENSE_ENERGY = b.comment("FE per tick the Core Condenser uses while it takes in resources.").defineInRange("energy", 100, 0, 100000);
        b.pop().push("synthesis");
        SYNTHESIS_TICKS = b.comment("Ticks the Synthesis Chamber needs for one core. 20 ticks = 1 second.").defineInRange("ticks", 400, 1, 72000);
        SYNTHESIS_ENERGY = b.comment("FE per tick the Synthesis Chamber uses, times the higher tier of the two cores.").defineInRange("energy", 20, 0, 100000);
        b.pop().push("scanning");
        IMPRINT_COST = b.comment("Items the Eidos Scanner uses up to imprint a Protean Core.").defineInRange("itemCost", 32, 1, 64);
        IMPRINT_FLUID_COST = b.comment("Fluid (mB) the Eidos Scanner uses up to imprint a Protean Core.").defineInRange("fluidCost", 8000, 1, 16000);
        IMPRINT_ENERGY = b.comment("FE per tick the Eidos Scanner uses while it works (200 ticks).").defineInRange("energy", 1000, 0, 100000);
        IMPRINT_TICKS = b.comment("Base run time of an imprinted core, in ticks.").defineInRange("runTicks", 2400, 20, 1728000);
        IMPRINT_FLUID_YIELD = b.comment("Fluid (mB) an imprinted fluid core makes per run.").defineInRange("fluidYield", 250, 1, 16000);
        DENIED = b.comment("Items and fluids that can never be scanned, e.g. \"somemod:creative_cell\".",
                "The tag #ergon:scan_denied (items and fluids) does the same from a datapack.")
                .defineListAllowEmpty(List.of("denied"), List::of, o -> o instanceof String);
        b.pop().push("storage");
        COLLECTOR_RANGE = b.comment("How far (blocks) a Collector gathers from fabricators.").defineInRange("collectorRange", 4, 1, 16);
        b.pop().push("compatibility");
        PREFERRED_MODS = b.comment("When several mods add the same material, cores make the one from the first mod in this list.")
                .defineListAllowEmpty(List.of("preferredMods"), () -> List.of("minecraft", "alltheores", "ftbmaterials", "thermal", "mekanism", "immersiveengineering", "create"), o -> o instanceof String);
        b.pop();
        SPEC = b.build();
    }

    private ErgonConfig() {}
}
