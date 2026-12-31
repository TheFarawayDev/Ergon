package com.thefarawaydev.ergon.devtest;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Product;
import com.thefarawaydev.ergon.pattern.Stat;
import com.thefarawaydev.ergon.pattern.Trait;
import com.thefarawaydev.ergon.pattern.Tier;
import com.thefarawaydev.ergon.content.ScannerBlockEntity;
import com.thefarawaydev.ergon.content.CollectorBlockEntity;
import com.thefarawaydev.ergon.content.FoundationRecipe;
import com.thefarawaydev.ergon.content.Compaction;
import com.thefarawaydev.ergon.content.CompactorBlockEntity;
import com.thefarawaydev.ergon.content.CondenserBlockEntity;
import com.thefarawaydev.ergon.content.DynamoBlockEntity;
import com.thefarawaydev.ergon.content.Layout;
import com.thefarawaydev.ergon.content.ReactorBlockEntity;
import com.thefarawaydev.ergon.content.MachineBlock;
import com.thefarawaydev.ergon.content.MachineBlockEntity;
import com.thefarawaydev.ergon.content.ModContent;
import com.thefarawaydev.ergon.content.FabricatorBlockEntity;
import com.thefarawaydev.ergon.content.SynthesizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The mechanics, checked in a running world. */
final class Checks {
    static final BlockPos ORIGIN = new BlockPos(0, 180, 0);
    private static final BlockPos LAB = ORIGIN.offset(40, 0, 0);

    private Checks() {}

    private static void check(String what, boolean ok, Object... detail) {
        if (ok) DevTest.LOG.info("[TEST] PASS {}", what);
        else DevTest.LOG.error("[TEST] FAIL {} {}", what, List.of(detail));
    }

    private static CoreData core(String pattern) {
        return CoreData.of(Compat.id(pattern));
    }

    private static <T extends MachineBlockEntity> T place(ServerLevel level, BlockPos pos, Block block, Class<T> type) {
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        return type.cast(level.getBlockEntity(pos));
    }

    static ServerLevel levelOf(ServerPlayer player) {
        //#if MC>=12001
        //$$ return player.serverLevel();
        //#else
        return (ServerLevel) player.level;
        //#endif
    }

    static boolean ready(ServerPlayer player) {
        return levelOf(player).isPositionEntityTicking(LAB) && levelOf(player).isPositionEntityTicking(LAB.offset(14, 0, 12));
    }

    /** Runs a machine with a full battery. */
    private static void tick(MachineBlockEntity be, int times) {
        for (int i = 0; i < times; i++) {
            be.energy = be.maxEnergy;
            be.serverTick((ServerLevel) be.getLevel());
        }
    }

    private static int count(MachineBlockEntity be, Item item) {
        int n = 0;
        for (int i = 0; i < be.items.getSlots(); i++) if (be.items.getStackInSlot(i).is(item)) n += be.items.getStackInSlot(i).getCount();
        return n;
    }

    static void run(ServerPlayer player) {
        ServerLevel level = levelOf(player);
        for (BlockPos p : BlockPos.betweenClosed(LAB.offset(-2, -1, -2), LAB.offset(14, -1, 12))) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());

        // Patterns
        long vanilla = Patterns.all().stream().filter(b -> b.product() == null || b.product().id().getNamespace().equals("minecraft")).count();
        check("patterns loaded: " + Patterns.all().size(), vanilla >= 55, vanilla);
        Set<ResourceLocation> reach = new HashSet<>(List.of(Pattern.BLANK));
        for (int i = 0; i < 20; i++) for (Pattern b : Patterns.all())
            if (!b.foundation().isEmpty() || b.parentA() != null && reach.contains(b.parentA()) && reach.contains(b.parentB())) reach.add(b.id());
        check("every pattern can be reached", reach.size() == Patterns.all().size(), Patterns.all().stream().map(Pattern::id).filter(b -> !reach.contains(b)).toList());

        // Crafting recipes
        long recipes = level.getRecipeManager().getRecipeIds().filter(r -> r.getNamespace().equals("ergon")).count();
        check("recipes loaded: " + recipes, recipes == 39, recipes);
        check("crafting a foundation core", core("cobblestone").equals(craft(level, CoreData.BLANK.toStack(), Items.COBBLESTONE)));
        check("foundation cores accept any log", core("wood").equals(craft(level, CoreData.BLANK.toStack(), Items.SPRUCE_LOG)));
        check("only Blank Cores can be crafted on", craft(level, core("sand").toStack(), Items.COBBLESTONE) == null);

        // Fabricator
        FabricatorBlockEntity clay = place(level, LAB, ModContent.FABRICATORS.get(Tier.PELOS).get(), FabricatorBlockEntity.class);
        check("clay fabricator refuses tier 2", clay.automation.insertItem(0, core("coal").toStack(), false).getCount() == 1);
        check("fabricator refuses Blank and Protean Cores", clay.automation.insertItem(0, CoreData.BLANK.toStack(), false).getCount() == 1 && clay.automation.insertItem(0, core("protean").toStack(), false).getCount() == 1);
        ItemStack three = core("cobblestone").toStack();
        three.setCount(3);
        check("clay fabricator holds one core", clay.automation.insertItem(0, three, false).getCount() == 2);
        check("pipes can't take cores", clay.automation.extractItem(0, 1, false).isEmpty());
        check("pipes can't fill output slots", clay.automation.insertItem(3, new ItemStack(Items.DIRT), false).getCount() == 1);
        for (int i = 0; i < 50; i++) clay.serverTick(level);
        check("no power, no work", clay.progress == 0 && !clay.getBlockState().getValue(MachineBlock.LIT));
        tick(clay, 299);
        int early = count(clay, Items.COBBLESTONE);
        check("lights up while running", level.getBlockState(LAB).getValue(MachineBlock.LIT));
        check("one tier 1 core uses 10 FE per tick", clay.energy == clay.maxEnergy - 10, clay.energy);
        tick(clay, 1);
        check("cobblestone after exactly 300 ticks", early == 0 && count(clay, Items.COBBLESTONE) == 1, early, count(clay, Items.COBBLESTONE));
        tick(clay, 300 * 200);
        check("crystals grow: " + count(clay, ModContent.CRYSTALS.get(Tier.PELOS).get()), count(clay, ModContent.CRYSTALS.get(Tier.PELOS).get()) > 0);
        HopperBlockEntity hopper = hopper(level, LAB);
        check("vanilla hopper empties a fabricator", !hopper.isEmpty());

        FabricatorBlockEntity top = place(level, LAB.offset(2, 0, 0), ModContent.FABRICATORS.get(Tier.ADAMAS).get(), FabricatorBlockEntity.class);
        ItemStack best = core("iron").withAll(10).with(Stat.LUCK, 1).toStack();
        best.setCount(16);
        top.items.insertItem(0, best, false);
        top.items.insertItem(1, new ItemStack(ModContent.AETHER.get(), 2), false);
        tick(top, 120); // 1200 / (2 ratings * 2.5 fabricator * 2 catalyst)
        check("16 perfect cores make 48 iron in 120 ticks", count(top, Items.IRON_INGOT) == 48, count(top, Items.IRON_INGOT), top.maxProgress);
        check("one aether used", top.items.getStackInSlot(1).getCount() == 1);
        tick(top, 5000);
        check("full fabricator stops cleanly", count(top, Items.IRON_INGOT) <= 9 * 64);

        FabricatorBlockEntity wet = place(level, LAB.offset(4, 0, 0), ModContent.FABRICATORS.get(Tier.CHALKOS).get(), FabricatorBlockEntity.class);
        wet.items.insertItem(0, core("water").toStack(), false);
        tick(wet, 480); // 600 / 1.25
        check("water core fills the tank", wet.tanks[0].getFluidAmount() == 1000 && wet.tanks[0].getFluid().getFluid() == Fluids.WATER, wet.tanks[0].getFluidAmount());
        check("pipes can drain a fabricator", wet.fluids.drain(250, IFluidHandler.FluidAction.EXECUTE).getAmount() == 250);
        check("pipes can't fill a fabricator", wet.fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0);

        // Synthesis Chamber
        SynthesizerBlockEntity chamber = place(level, LAB.offset(6, 0, 0), ModContent.SYNTHESIZER.get(), SynthesizerBlockEntity.class);
        check("sand + clay = water", synthesize(chamber, "sand", "clay", new ItemStack(Items.REDSTONE, 64)).contains("ergon:water"));
        check("parents stay", !chamber.items.getStackInSlot(0).isEmpty() && !chamber.items.getStackInSlot(1).isEmpty());
        check("each new core uses a Blank Core and 2 catalysts", chamber.items.getStackInSlot(2).getCount() == 32 && chamber.items.getStackInSlot(3).isEmpty(), chamber.items.getStackInSlot(2));
        check("redstone can't reach tier 3", !synthesize(chamber, "copper", "coal", new ItemStack(Items.REDSTONE, 64)).contains("ergon:iron"));
        check("charged flux reaches iron", synthesize(chamber, "copper", "coal", new ItemStack(ModContent.CHARGED_FLUX.get(), 64)).contains("ergon:iron"));
        CoreData line = core("sand");
        Random random = new Random(1);
        int generations = 0;
        for (; !line.isPerfect() && generations < 500; generations++) line = CoreData.synthesize(line, line, 5, random);
        check("stats climb to 10 in " + generations + " generations", line.isPerfect() && generations < 60);

        // Stats and traits
        CoreData plain = core("iron"), odd = plain.with(Stat.LUCK, 7).with(Stat.POTENCY, 3).with(Trait.RADIANT);
        check("cores remember stats and trait", CoreData.of(odd.toStack()).equals(odd) && odd.get(Stat.LUCK) == 7 && odd.get(Stat.STABILITY) == 1, CoreData.of(odd.toStack()));
        check("grades", plain.grade().equals("E") && plain.withAll(10).grade().equals("S") && plain.withAll(5).grade().equals("C"));
        check("each stat does its job", plain.with(Stat.SPEED, 10).ticks(1) * 2 == plain.ticks(1) && plain.with(Stat.OUTPUT, 10).amountPerRun(4) == 12 && plain.with(Stat.EFFICIENCY, 10).energyPerTick(2) == plain.energyPerTick(1)
                && plain.with(Stat.LUCK, 10).doubleChance() > 0.2 && plain.with(Stat.POTENCY, 10).reactorPower(1) == 3 * plain.reactorPower(1));
        Random dice = new Random(3);
        int steady = 0, shaky = 0, traits = 0;
        for (int i = 0; i < 4000; i++) {
            if (CoreData.synthesize(core("copper").withAll(10), core("coal").withAll(10), 3, dice).patternId().equals(Compat.id("iron"))) steady++;
            CoreData made = CoreData.synthesize(core("copper"), core("coal"), 3, dice);
            if (made.patternId().equals(Compat.id("iron"))) shaky++;
            if (made.trait() != Trait.NONE) traits++;
        }
        check("stability helps synthesis", steady > shaky * 1.2, steady, shaky);
        check("traits turn up now and then: " + traits + " in 4000", traits > 100 && traits < 500);

        // Cuboid Outpost's own materials
        if (net.minecraftforge.fml.ModList.get().isLoaded("cuboidmod")) {
            for (String id : List.of("silica", "cellulose", "protein_paste", "protein_fiber", "carbon_nanotube", "notsogudium", "kudbebedda", "notarfbadium", "wikidium", "thatldu")) {
                Pattern p = Patterns.get(Compat.id(id));
                check("Cuboid core: " + id, p != null && p.product() != null && p.parentA() != null && Compat.idOf(p.product().asItem()).getNamespace().equals("cuboidmod"), p == null ? "missing" : p.product());
            }
            net.minecraft.world.item.Item metal = Patterns.get(Compat.id("notsogudium")).product().asItem();
            check("Cuboid metals pack into blocks", Compaction.up(level, metal) != null, metal);
            CondenserBlockEntity cuboid = place(level, LAB.offset(10, 0, 8), ModContent.CONDENSER.get(), CondenserBlockEntity.class);
            cuboid.items.insertItem(CondenserBlockEntity.BLANK, CoreData.BLANK.toStack(), false);
            cuboid.automation.insertItem(0, new ItemStack(Compaction.up(level, metal).to(), 57), false);
            tick(cuboid, 80);
            check("57 Notsogudium blocks make its core", CoreData.of(cuboid.items.getStackInSlot(4)).equals(core("notsogudium").withAll(3)), cuboid.progress);
        }

        // Packing
        check("iron packs into blocks", Compaction.up(level, Items.IRON_INGOT) != null && Compaction.up(level, Items.IRON_INGOT).to() == Items.IRON_BLOCK && Compaction.up(level, Items.IRON_INGOT).count() == 9);
        check("nuggets pack into ingots", Compaction.up(level, Items.IRON_NUGGET) != null && Compaction.up(level, Items.IRON_NUGGET).to() == Items.IRON_INGOT);
        check("only two-way recipes count", Compaction.up(level, Items.QUARTZ) == null && Compaction.up(level, Items.GLOWSTONE_DUST) == null && Compaction.up(level, Items.OAK_PLANKS) == null && Compaction.up(level, Items.STRING) == null, Compaction.up(level, Items.STRING));
        CompactorBlockEntity compactor = place(level, LAB.offset(10, 0, 0), ModContent.COMPACTOR.get(), CompactorBlockEntity.class);
        check("compactor refuses what it can't pack", compactor.automation.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1);
        compactor.automation.insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);
        compactor.automation.insertItem(1, new ItemStack(Items.IRON_INGOT, 20), false);
        tick(compactor, 40);
        check("84 ingots become 9 blocks and 3 ingots", count(compactor, Items.IRON_BLOCK) == 9 && count(compactor, Items.IRON_INGOT) == 3, count(compactor, Items.IRON_BLOCK), count(compactor, Items.IRON_INGOT));
        compactor.press(Layout.UNPACK);
        compactor.items.setStackInSlot(0, new ItemStack(Items.GOLD_BLOCK, 2));
        tick(compactor, 40);
        check("and back again", count(compactor, Items.GOLD_INGOT) == 18, count(compactor, Items.GOLD_INGOT));

        // Core Condenser
        CondenserBlockEntity condenser = place(level, LAB.offset(10, 0, 4), ModContent.CONDENSER.get(), CondenserBlockEntity.class);
        condenser.items.insertItem(CondenserBlockEntity.BLANK, CoreData.BLANK.toStack(), false);
        check("condenser refuses what no core makes", condenser.automation.insertItem(0, new ItemStack(Items.SADDLE), false).getCount() == 1);
        condenser.automation.insertItem(0, new ItemStack(Items.IRON_BLOCK, 56), false); // 504 ingots
        condenser.automation.insertItem(1, new ItemStack(Items.IRON_INGOT, 4), false);
        condenser.automation.insertItem(2, new ItemStack(Items.IRON_NUGGET, 27), false); // 3 ingots
        tick(condenser, 60);
        check("511 of 512 iron is not enough", condenser.progress == 511 && condenser.items.getStackInSlot(4).isEmpty(), condenser.progress, condenser.maxProgress);
        check("condenser sticks to one resource", condenser.automation.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).getCount() == 1);
        condenser.automation.insertItem(1, new ItemStack(Items.IRON_INGOT, 5), false);
        tick(condenser, 5);
        CoreData pressed = CoreData.of(condenser.items.getStackInSlot(4));
        check("512 iron make an Iron Core with stats of 3", pressed.equals(core("iron").withAll(3)) && condenser.progress == 4, pressed, condenser.progress);
        condenser.press(Layout.RESET);
        condenser.items.setStackInSlot(1, ItemStack.EMPTY);
        check("rarer resources take less", Compaction.units(Patterns.get(Compat.id("cobblestone"))) == 2048 && Compaction.units(Patterns.get(Compat.id("diamond"))) == 128 && Compaction.units(Patterns.get(Compat.id("nether_star"))) == 8);
        check("condenser takes fluids some core makes", condenser.fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000);
        tick(condenser, 5);
        check("and counts them", condenser.progress == 4 && condenser.target() != null && condenser.target().id().equals(Compat.id("lava")), condenser.progress);

        // Core Reactor
        ReactorBlockEntity reactor = place(level, LAB.offset(0, 60, 0), ModContent.REACTOR.get(), ReactorBlockEntity.class);
        check("reactor refuses Blank Cores", reactor.automation.insertItem(0, CoreData.BLANK.toStack(), false).getCount() == 1);
        ItemStack common = core("cobblestone").toStack();
        common.setCount(16);
        reactor.automation.insertItem(0, common, false);
        int sixteen = reactor.output();
        reactor.items.setStackInSlot(0, core("iron").toStack());
        check("16 common cores match one iron core: 32 FE", sixteen == 32 && reactor.output() == 32, sixteen, reactor.output());
        reactor.items.insertItem(1, core("gold").toStack(), false);
        check("mixing cores adds 5%", reactor.output() == 67, reactor.output());
        for (int i = 0; i < 100; i++) reactor.serverTick(level);
        check("cores make power and stay", reactor.energy == 6700 && !reactor.items.getStackInSlot(0).isEmpty(), reactor.energy);

        // Eidos Scanner
        ScannerBlockEntity scanner = place(level, LAB.offset(8, 0, 0), ModContent.SCANNER.get(), ScannerBlockEntity.class);
        check("scanner refuses ordinary cores", scanner.automation.insertItem(0, core("iron").toStack(), false).getCount() == 1);
        check("scanner refuses bedrock", scanner.automation.insertItem(1, new ItemStack(Items.BEDROCK), false).getCount() == 1);
        check("scanner refuses tools", scanner.automation.insertItem(1, new ItemStack(Items.DIAMOND_SWORD), false).getCount() == 1);
        check("scanner refuses cores as samples", scanner.automation.insertItem(1, CoreData.BLANK.toStack(), false).getCount() == 1);
        check("scanner refuses spawn eggs", scanner.automation.insertItem(1, new ItemStack(Items.COW_SPAWN_EGG), false).getCount() == 1);
        ItemStack named = new ItemStack(Items.DIAMOND);
        Compat.setName(named, Compat.text("x"));
        check("scanner refuses items carrying data", scanner.automation.insertItem(1, named, false).getCount() == 1);
        scanner.items.insertItem(0, core("protean").toStack(), false);
        scanner.items.insertItem(1, new ItemStack(Items.DIAMOND_BLOCK, 40), false);
        tick(scanner, 200);
        CoreData taught = CoreData.of(scanner.items.getStackInSlot(2));
        check("scanning an item", "item|minecraft:diamond_block".equals(taught.imprint()) && scanner.items.getStackInSlot(1).getCount() == 8 && scanner.items.getStackInSlot(0).isEmpty(), taught);
        FabricatorBlockEntity gold = place(level, LAB.offset(0, 0, 4), ModContent.FABRICATORS.get(Tier.CHRYSOS).get(), FabricatorBlockEntity.class);
        gold.items.insertItem(0, taught.toStack(), false);
        tick(gold, 1200);
        check("scanned core makes it", count(gold, Items.DIAMOND_BLOCK) == 1, count(gold, Items.DIAMOND_BLOCK));
        scanner = place(level, LAB.offset(8, 0, 0), ModContent.SCANNER.get(), ScannerBlockEntity.class);
        scanner.items.insertItem(0, core("protean").toStack(), false);
        check("scanner takes piped fluid", scanner.fluids.fill(new FluidStack(Fluids.LAVA, 9000), IFluidHandler.FluidAction.EXECUTE) == 9000);
        tick(scanner, 200);
        check("scanning a fluid", "fluid|minecraft:lava".equals(CoreData.of(scanner.items.getStackInSlot(2)).imprint()) && scanner.tanks[0].getFluidAmount() == 1000);

        // Collector
        int iron = count(top, Items.IRON_INGOT);
        CollectorBlockEntity collector = place(level, LAB.offset(3, 0, 2), ModContent.COLLECTOR.get(), CollectorBlockEntity.class);
        tick(collector, 40);
        check("collector gathers items", count(collector, Items.IRON_INGOT) == iron && count(top, Items.IRON_INGOT) == 0, iron, count(collector, Items.IRON_INGOT));
        check("collector gathers fluids", collector.tanks[0].getFluidAmount() == 750 && wet.tanks[0].isEmpty());
        collector.items.setStackInSlot(20, new ItemStack(Items.REDSTONE, 40));
        collector.press(Layout.COMPACT);
        tick(collector, 20);
        check("collector packs into blocks", count(collector, Items.REDSTONE_BLOCK) == 4 && count(collector, Items.REDSTONE) == 4 && count(collector, Items.IRON_BLOCK) == iron / 9, count(collector, Items.REDSTONE_BLOCK), count(collector, Items.IRON_BLOCK));
        collector.press(Layout.COMPACT);
        level.setBlockAndUpdate(LAB.offset(3, 1, 2), Blocks.CHEST.defaultBlockState());
        collector.press(Layout.EJECT);
        for (int i = 0; i < 20; i++) collector.eject(level);
        collector.press(Layout.EJECT);
        check("collector ejects into a chest", count(collector, Items.IRON_BLOCK) == 0 && ((net.minecraft.world.Container) level.getBlockEntity(LAB.offset(3, 1, 2))).countItem(Items.IRON_BLOCK) == iron / 9);
        check("collector leaves the cores", top.items.getStackInSlot(0).getCount() == 16);

        // Dynamo, high up so that only one fabricator is in range
        BlockPos sky = LAB.offset(0, 30, 0);
        DynamoBlockEntity dynamo = place(level, sky, ModContent.DYNAMOS.get(Tier.PELOS).get(), DynamoBlockEntity.class);
        FabricatorBlockEntity fed = place(level, sky.offset(6, 0, 0), ModContent.FABRICATORS.get(Tier.PELOS).get(), FabricatorBlockEntity.class);
        check("dynamo refuses what doesn't burn", dynamo.automation.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1);
        dynamo.items.insertItem(0, new ItemStack(Items.COAL, 2), false);
        for (int i = 0; i < 100; i++) dynamo.serverTick(level);
        check("dynamo makes 40 FE per tick and shares it wirelessly", dynamo.energy + fed.energy == 4000 && fed.energy >= 3900, dynamo.energy, fed.energy);
        check("one coal burns at a time", dynamo.items.getStackInSlot(0).getCount() == 1 && dynamo.progress == 1500, dynamo.progress);
        check("cables can draw from a dynamo", dynamo.power.canExtract() && !dynamo.power.canReceive() && fed.power.canReceive() && !fed.power.canExtract());
        dynamo.items.setStackInSlot(0, new ItemStack(Items.LAVA_BUCKET));
        dynamo.progress = 0;
        dynamo.serverTick(level);
        check("lava leaves its bucket", dynamo.automation.extractItem(0, 1, false).is(Items.BUCKET));
        //#if MC>=12100
        //$$ check("power is exposed to other mods", level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, sky, Direction.UP) != null);
        //#else
        check("power is exposed to other mods", dynamo.getCapability(com.thefarawaydev.ergon.content.Caps.ENERGY, Direction.UP).isPresent());
        //#endif

        // Saving
        //#if MC>=12100
        //$$ CompoundTag saved = collector.saveWithFullMetadata(level.registryAccess());
        //$$ BlockEntity loaded = BlockEntity.loadStatic(collector.getBlockPos(), collector.getBlockState(), saved, level.registryAccess());
        //#else
        CompoundTag saved = collector.saveWithFullMetadata();
        BlockEntity loaded = BlockEntity.loadStatic(collector.getBlockPos(), collector.getBlockState(), saved);
        //#endif
        check("contents survive saving", loaded instanceof CollectorBlockEntity a && a.tanks[0].getFluidAmount() == 750);

        // Unpowered machines sit still; packing works in a fabricator too
        FabricatorBlockEntity packer = place(level, LAB.offset(2, 0, 4), ModContent.FABRICATORS.get(Tier.ADAMAS).get(), FabricatorBlockEntity.class);
        packer.press(Layout.COMPACT);
        packer.items.insertItem(0, best, false);
        tick(packer, 240 * 3);
        check("fabricator packs as it goes", count(packer, Items.IRON_BLOCK) == 16 && count(packer, Items.IRON_INGOT) == 0, count(packer, Items.IRON_BLOCK), count(packer, Items.IRON_INGOT));

        // Tools, through the same path as a real click
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.TUNING_MODULE.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, core("gold").withAll(4).with(Stat.LUCK, 10).toStack());
        player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        check("tuning module raises every stat", CoreData.of(player.getOffhandItem()).equals(core("gold").withAll(5).with(Stat.LUCK, 10)), CoreData.of(player.getOffhandItem()));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.WRENCH.get()));
        click(player, level, top.getBlockPos());
        check("wrench turns a machine", level.getBlockState(top.getBlockPos()).getValue(MachineBlock.FACING) == Direction.WEST && player.containerMenu == player.inventoryMenu, level.getBlockState(top.getBlockPos()));
        check("turning keeps the contents", level.getBlockEntity(top.getBlockPos()) instanceof FabricatorBlockEntity f && f.items.getStackInSlot(0).getCount() == 16);
        player.setShiftKeyDown(true);
        click(player, level, top.getBlockPos());
        player.setShiftKeyDown(false);
        List<ItemStack> drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(top.getBlockPos()).inflate(3)).stream().map(e -> e.getItem()).toList();
        check("sneaking takes it down with everything in it", level.getBlockState(top.getBlockPos()).isAir() && drops.stream().filter(i -> i.is(ModContent.CORE.get())).mapToInt(ItemStack::getCount).sum() == 16
                && drops.stream().anyMatch(i -> i.is(ModContent.FABRICATORS.get(Tier.ADAMAS).get().asItem())), drops);
        player.setItemInHand(InteractionHand.MAIN_HAND, core("clay").toStack());
        clay.items.setStackInSlot(0, ItemStack.EMPTY);
        click(player, level, LAB);
        check("cores go in by hand", CoreData.of(clay.items.getStackInSlot(0)).equals(core("clay")) && player.containerMenu == player.inventoryMenu);
        player.getInventory().clearContent();
        click(player, level, LAB);
        check("empty hand opens the screen", player.containerMenu instanceof com.thefarawaydev.ergon.menu.MachineMenu);
        player.closeContainer();

        for (Product p : List.of(Product.item(Items.NETHER_STAR, 1), Product.fluid(Fluids.FLOWING_LAVA, 5)))
            check("product round trip " + p.key(), p.id().equals(Product.imprint(p.key()).id()));
    }

    private static void click(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static HopperBlockEntity hopper(ServerLevel level, BlockPos above) {
        BlockPos pos = above.below();
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity.suckInItems(level, hopper);
        return hopper;
    }

    /** Runs until the catalysts are gone and returns every pattern that came out. */
    private static Set<String> synthesize(SynthesizerBlockEntity t, String a, String b, ItemStack catalyst) {
        for (int i = 0; i < t.items.getSlots(); i++) t.items.setStackInSlot(i, ItemStack.EMPTY);
        t.items.insertItem(0, core(a).toStack(), false);
        t.items.insertItem(1, core(b).toStack(), false);
        ItemStack blanks = CoreData.BLANK.toStack();
        blanks.setCount(64);
        t.items.insertItem(2, blanks, false);
        t.items.insertItem(3, catalyst, false);
        Set<String> out = new HashSet<>();
        for (int n = 0; n < 32; n++) {
            tick(t, 400);
            for (int i = 4; i < t.items.getSlots(); i++) {
                if (!t.items.getStackInSlot(i).isEmpty()) out.add(CoreData.of(t.items.getStackInSlot(i)).patternId().toString());
                t.items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        return out;
    }

    private static CoreData craft(ServerLevel level, ItemStack middle, Item around) {
        //#if MC>=12100
        //$$ java.util.List<ItemStack> list = new java.util.ArrayList<>();
        //$$ for (int i = 0; i < 9; i++) list.add(i == 4 ? middle : new ItemStack(around));
        //$$ var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, list);
        //$$ return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).filter(r -> r.value() instanceof FoundationRecipe)
        //$$         .map(r -> CoreData.of(r.value().assemble(grid, level.registryAccess()))).orElse(null);
        //#else
        net.minecraft.world.inventory.AbstractContainerMenu menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            //#if MC>=11900
            //$$ @Override
            //$$ public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
            //$$     return ItemStack.EMPTY;
            //$$ }
            //#endif

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                return true;
            }

            @Override
            public void slotsChanged(net.minecraft.world.Container c) {}
        };
        //#if MC>=12001
        //$$ var grid = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 3, 3);
        //#else
        var grid = new net.minecraft.world.inventory.CraftingContainer(menu, 3, 3);
        //#endif
        for (int i = 0; i < 9; i++) grid.setItem(i, i == 4 ? middle : new ItemStack(around));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).filter(r -> r instanceof FoundationRecipe)
                //#if MC>=12001
                //$$ .map(r -> CoreData.of(r.assemble(grid, level.registryAccess()))).orElse(null);
                //#else
                .map(r -> CoreData.of(r.assemble(grid))).orElse(null);
                //#endif
        //#endif
    }

    /** A small showroom for the screenshots. */
    static void scene(ServerPlayer player) {
        ServerLevel level = levelOf(player);
        level.setDayTime(5000);
        for (BlockPos p : BlockPos.betweenClosed(ORIGIN.offset(-8, -1, -6), ORIGIN.offset(24, -1, 16)))
            level.setBlockAndUpdate(p, (p.getX() + p.getZ()) % 2 == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
        String[] running = {"clay", "copper", "iron", "gold", "netherite"};
        for (Tier t : Tier.values()) {
            int x = t.ordinal() * 2;
            FabricatorBlockEntity f = place(level, ORIGIN.offset(x, 0, 2), ModContent.FABRICATORS.get(t).get(), FabricatorBlockEntity.class);
            f.items.insertItem(0, core(running[t.ordinal()]).toStack(), false);
            f.energy = f.maxEnergy;
            for (int y = 0; y < 2; y++) level.setBlockAndUpdate(ORIGIN.offset(x, y, -1), ModContent.CASINGS.get(t).get().defaultBlockState());
            DynamoBlockEntity d = place(level, ORIGIN.offset(x, 0, 6), ModContent.DYNAMOS.get(t).get(), DynamoBlockEntity.class);
            if (t != Tier.PELOS) d.items.insertItem(0, new ItemStack(Items.COAL_BLOCK, 64), false);
            d.energy = d.maxEnergy / 2;
        }
        FabricatorBlockEntity show = (FabricatorBlockEntity) level.getBlockEntity(ORIGIN.offset(6, 0, 2));
        ItemStack cores = core("gold").toStack();
        cores.setCount(8);
        show.items.setStackInSlot(0, cores);
        show.items.insertItem(1, new ItemStack(ModContent.LUMINOUS_FLUX.get(), 20), false);
        tick(show, 1000);
        show.tanks[0].fill(new FluidStack(Fluids.LAVA, 20000), IFluidHandler.FluidAction.EXECUTE);
        show.energy = show.maxEnergy * 2 / 3;

        SynthesizerBlockEntity chamber = place(level, ORIGIN.offset(10, 0, 2), ModContent.SYNTHESIZER.get(), SynthesizerBlockEntity.class);
        chamber.items.insertItem(0, core("copper").toStack(), false);
        chamber.items.insertItem(1, core("coal").toStack(), false);
        ItemStack blanks = CoreData.BLANK.toStack();
        blanks.setCount(30);
        chamber.items.insertItem(2, blanks, false);
        chamber.items.insertItem(3, new ItemStack(ModContent.CHARGED_FLUX.get(), 40), false);
        tick(chamber, 1500);
        ScannerBlockEntity scanner = place(level, ORIGIN.offset(12, 0, 2), ModContent.SCANNER.get(), ScannerBlockEntity.class);
        ItemStack proteans = core("protean").toStack();
        proteans.setCount(3);
        scanner.items.insertItem(0, proteans, false);
        scanner.items.insertItem(1, new ItemStack(Items.EMERALD, 64), false);
        scanner.fluids.fill(new FluidStack(Fluids.WATER, 6000), IFluidHandler.FluidAction.EXECUTE);
        scanner.energy = scanner.maxEnergy;
        CollectorBlockEntity collector = place(level, ORIGIN.offset(14, 0, 2), ModContent.COLLECTOR.get(), CollectorBlockEntity.class);
        collector.items.insertItem(0, new ItemStack(Items.GOLD_INGOT, 64), false);
        collector.items.insertItem(1, new ItemStack(ModContent.CRYSTALS.get(Tier.CHRYSOS).get(), 5), false);
        collector.fluids.fill(new FluidStack(Fluids.WATER, 24000), IFluidHandler.FluidAction.EXECUTE);
        collector.fluids.fill(new FluidStack(Fluids.LAVA, 9000), IFluidHandler.FluidAction.EXECUTE);
        collector.press(Layout.COMPACT);

        CondenserBlockEntity condenser = place(level, ORIGIN.offset(10, 0, 6), ModContent.CONDENSER.get(), CondenserBlockEntity.class);
        condenser.items.insertItem(CondenserBlockEntity.BLANK, blanks.copy(), false);
        condenser.items.insertItem(0, new ItemStack(Items.REDSTONE_BLOCK, 40), false);
        condenser.items.insertItem(1, new ItemStack(Items.REDSTONE, 64), false);
        ReactorBlockEntity reactor = place(level, ORIGIN.offset(12, 0, 6), ModContent.REACTOR.get(), ReactorBlockEntity.class);
        String[] fuel = {"cobblestone", "water", "lava", "gold", "diamond"};
        for (int i = 0; i < fuel.length; i++) {
            ItemStack some = core(fuel[i]).withAll(4).toStack();
            some.setCount(16 - i * 3);
            reactor.items.insertItem(i, some, false);
        }
        CompactorBlockEntity compactor = place(level, ORIGIN.offset(14, 0, 6), ModContent.COMPACTOR.get(), CompactorBlockEntity.class);
        compactor.items.insertItem(0, new ItemStack(Items.COAL, 40), false);
        compactor.items.insertItem(1, new ItemStack(Items.GOLD_NUGGET, 50), false);
    }

    static ItemStack tunedCore() {
        return core("iron").withAll(6).with(Stat.SPEED, 10).with(Stat.LUCK, 2).with(Trait.OVERCLOCKED).toStack();
    }

    static void fillInventory(ServerPlayer player) {
        player.getInventory().clearContent();
        int i = 0;
        List<ItemStack> show = new java.util.ArrayList<>();
        for (var item : List.of(ModContent.WRENCH, ModContent.TUNING_MODULE, ModContent.CHARGED_FLUX, ModContent.LUMINOUS_FLUX, ModContent.AETHER, ModContent.PLATES.get(Tier.SIDEROS), ModContent.CRYSTALS.get(Tier.ADAMAS))) show.add(new ItemStack(item.get()));
        for (var m : ModContent.MODULES.values()) show.add(new ItemStack(m.get()));
        for (var b : List.of(ModContent.FABRICATORS.get(Tier.CHALKOS), ModContent.DYNAMOS.get(Tier.PELOS), ModContent.SYNTHESIZER, ModContent.COLLECTOR, ModContent.SCANNER, ModContent.CONDENSER, ModContent.REACTOR, ModContent.COMPACTOR)) show.add(new ItemStack(b.get()));
        for (String n : List.of("blank", "cobblestone", "water", "lava", "redstone", "gold", "diamond", "blaze", "ender", "nether_star", "dragon")) show.add(core(n).toStack());
        show.add(tunedCore());
        for (ItemStack s : show) player.getInventory().setItem(i++, s);
        for (Product p : List.of(Product.item(Items.MELON, 1), Product.fluid(Fluids.LAVA, 1), Product.item(Items.TNT, 1)))
            player.getInventory().setItem(i++, core("protean").withImprint(p).toStack());
        player.inventoryMenu.broadcastChanges();
    }
}
