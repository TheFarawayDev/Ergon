package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.Ergon;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Stat;
import com.thefarawaydev.ergon.pattern.Tier;
import com.thefarawaydev.ergon.menu.MachineMenu;
import net.minecraft.core.Registry;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
//#if MC>=12100
//$$ import net.neoforged.neoforge.capabilities.Capabilities;
//$$ import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
//$$ import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
//#else
import net.minecraftforge.common.extensions.IForgeMenuType;
//#endif
//#if MC>=12001
//$$ import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
//$$ import net.minecraft.world.level.material.MapColor;
//#else
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraft.world.level.material.Material;
//#endif

/** Everything Ergon adds to the game. */
public final class ModContent {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registry.ITEM_REGISTRY, Ergon.MODID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registry.BLOCK_REGISTRY, Ergon.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, Ergon.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registry.MENU_REGISTRY, Ergon.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registry.RECIPE_SERIALIZER_REGISTRY, Ergon.MODID);

    /** Items in the order they appear in the creative tab. */
    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();

    //#if MC>=12001
    //$$ private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registry.CREATIVE_MODE_TAB_REGISTRY, Ergon.MODID);
    //$$ static {
    //$$     TABS.register("ergon", () -> CreativeModeTab.builder().title(Compat.tr("itemGroup.ergon"))
    //$$             .icon(() -> new ItemStack(ModContent.FABRICATORS.get(Tier.SIDEROS).get()))
    //$$             .displayItems((params, out) -> {
    //$$                 for (Supplier<? extends Item> i : TAB_ITEMS) out.accept(new ItemStack(i.get()));
    //$$                 allCores(out::accept);
    //$$             }).build());
    //$$ }
    //#else
    public static final CreativeModeTab TAB = new CreativeModeTab("ergon") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(FABRICATORS.get(Tier.SIDEROS).get());
        }
    };
    //#endif

    // Tools
    public static final Supplier<Item> WRENCH = item("wrench", p -> new WrenchItem(p.stacksTo(1)));
    public static final Supplier<Item> TUNING_MODULE = item("tuning_module", p -> new TuningModuleItem(p.stacksTo(16), null));
    /** One module per stat, which raises only that one. */
    public static final Map<Stat, Supplier<Item>> MODULES = new EnumMap<>(Stat.class);

    static {
        for (Stat s : Stat.values()) MODULES.put(s, item(s.id + "_module", p -> new TuningModuleItem(p, s)));
    }

    // Catalysts, from weak to divine
    public static final Supplier<Item> CHARGED_FLUX = item("charged_flux", p -> new CatalystItem(p, 2, 1.25F));
    public static final Supplier<Item> LUMINOUS_FLUX = item("luminous_flux", p -> new CatalystItem(p, 3, 1.5F));
    public static final Supplier<Item> AETHER = item("aether", p -> new CatalystItem(p, 4, 2.0F));

    // One plate, crystal, casing, dynamo and fabricator per tier
    public static final Map<Tier, Supplier<Item>> PLATES = new EnumMap<>(Tier.class);
    public static final Map<Tier, Supplier<Item>> CRYSTALS = new EnumMap<>(Tier.class);
    public static final Map<Tier, Supplier<Block>> CASINGS = new EnumMap<>(Tier.class);
    public static final Map<Tier, Supplier<Block>> DYNAMOS = new EnumMap<>(Tier.class);
    public static final Map<Tier, Supplier<Block>> FABRICATORS = new EnumMap<>(Tier.class);

    static {
        for (Tier t : Tier.values()) PLATES.put(t, item(t.id + "_plate", Item::new));
        for (Tier t : Tier.values()) CRYSTALS.put(t, item(t.id + "_crystal", p -> new CrystalItem(p, t)));
        for (Tier t : Tier.values()) CASINGS.put(t, block(t.id + "_casing", () -> new Block(casing())));
        for (Tier t : Tier.values()) DYNAMOS.put(t, block(t.id + "_dynamo", () -> new MachineBlock(machine(), Shapes.block(), t, DynamoBlockEntity::new, () -> List.of(
                Compat.tr("tooltip.ergon.dynamo.output", Math.round(t.generation * ErgonConfig.GENERATION.get())), Compat.tr("tooltip.ergon.dynamo.range", ErgonConfig.DYNAMO_RANGE.get())))));
        for (Tier t : Tier.values()) FABRICATORS.put(t, block(t.id + "_fabricator", () -> new MachineBlock(machine(), Shapes.block(), t, FabricatorBlockEntity::new, () -> List.of(
                Compat.tr("tooltip.ergon.fabricator.capacity", t.capacity), Compat.tr("tooltip.ergon.fabricator.tier", t.title()), Compat.tr("tooltip.ergon.fabricator.speed", t.speed)))));
    }

    public static final Supplier<Block> SYNTHESIZER = block("synthesis_chamber", () -> new MachineBlock(machine(), Shapes.block(), Tier.CHALKOS, SynthesizerBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.synthesizer"))));
    public static final Supplier<Block> COLLECTOR = block("collector", () -> new MachineBlock(machine(), Shapes.block(), Tier.CHALKOS, CollectorBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.collector", ErgonConfig.COLLECTOR_RANGE.get()))));
    public static final Supplier<Block> SCANNER = block("eidos_scanner", () -> new MachineBlock(machine(), Shapes.block(), Tier.CHRYSOS, ScannerBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.scanner"), Compat.tr("tooltip.ergon.scanner.cost", ErgonConfig.IMPRINT_COST.get(), ErgonConfig.IMPRINT_FLUID_COST.get()))));
    public static final Supplier<Block> CONDENSER = block("core_condenser", () -> new MachineBlock(machine(), Shapes.block(), Tier.SIDEROS, CondenserBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.condenser"), Compat.tr("tooltip.ergon.condenser.common"))));
    public static final Supplier<Block> REACTOR = block("core_reactor", () -> new MachineBlock(machine(), Shapes.block(), Tier.SIDEROS, ReactorBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.reactor"), Compat.tr("tooltip.ergon.reactor.tiers"), Compat.tr("tooltip.ergon.dynamo.range", ErgonConfig.DYNAMO_RANGE.get()))));
    public static final Supplier<Block> COMPACTOR = block("compactor", () -> new MachineBlock(machine(), Shapes.block(), Tier.CHALKOS, CompactorBlockEntity::new,
            () -> List.of(Compat.tr("tooltip.ergon.compactor"))));

    /** Not in TAB_ITEMS: the tab lists one stack per pattern instead. */
    public static final Supplier<Item> CORE = ITEMS.register("core", () -> new CoreItem(new Item.Properties()));

    public static final Supplier<BlockEntityType<FabricatorBlockEntity>> FABRICATOR_BE = blockEntity("fabricator", FabricatorBlockEntity::new, FABRICATORS.values());
    public static final Supplier<BlockEntityType<DynamoBlockEntity>> DYNAMO_BE = blockEntity("dynamo", DynamoBlockEntity::new, DYNAMOS.values());
    public static final Supplier<BlockEntityType<SynthesizerBlockEntity>> SYNTHESIZER_BE = blockEntity("synthesis_chamber", SynthesizerBlockEntity::new, List.of(SYNTHESIZER));
    public static final Supplier<BlockEntityType<CollectorBlockEntity>> COLLECTOR_BE = blockEntity("collector", CollectorBlockEntity::new, List.of(COLLECTOR));
    public static final Supplier<BlockEntityType<ScannerBlockEntity>> SCANNER_BE = blockEntity("eidos_scanner", ScannerBlockEntity::new, List.of(SCANNER));
    public static final Supplier<BlockEntityType<CondenserBlockEntity>> CONDENSER_BE = blockEntity("core_condenser", CondenserBlockEntity::new, List.of(CONDENSER));
    public static final Supplier<BlockEntityType<ReactorBlockEntity>> REACTOR_BE = blockEntity("core_reactor", ReactorBlockEntity::new, List.of(REACTOR));
    public static final Supplier<BlockEntityType<CompactorBlockEntity>> COMPACTOR_BE = blockEntity("compactor", CompactorBlockEntity::new, List.of(COMPACTOR));

    //#if MC>=12100
    //$$ public static final Supplier<MenuType<MachineMenu>> MENU = MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
    //#else
    public static final Supplier<MenuType<MachineMenu>> MENU = MENUS.register("machine", () -> IForgeMenuType.create(MachineMenu::new));
    //#endif

    //#if MC>=12001
    //$$ public static final Supplier<RecipeSerializer<FoundationRecipe>> FOUNDATION = RECIPES.register("foundation", () -> new SimpleCraftingRecipeSerializer<>(FoundationRecipe::new));
    //#else
    public static final Supplier<RecipeSerializer<FoundationRecipe>> FOUNDATION = RECIPES.register("foundation", () -> new SimpleRecipeSerializer<>(FoundationRecipe::new));
    //#endif

    private ModContent() {}

    private static <T extends Item> Supplier<Item> item(String name, Function<Item.Properties, T> factory) {
        Supplier<Item> s = ITEMS.register(name, () -> factory.apply(properties()));
        TAB_ITEMS.add(s);
        return s;
    }

    private static Supplier<Block> block(String name, Supplier<Block> factory) {
        Supplier<Block> b = BLOCKS.register(name, factory);
        item(name, p -> new BlockItem(b.get(), p));
        return b;
    }

    private static Item.Properties properties() {
        //#if MC>=12001
        //$$ return new Item.Properties();
        //#else
        return new Item.Properties().tab(TAB);
        //#endif
    }

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String name, BlockEntityType.BlockEntitySupplier<T> factory, Collection<Supplier<Block>> blocks) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(factory, blocks.stream().map(Supplier::get).toArray(Block[]::new)).build(null));
    }

    private static BlockBehaviour.Properties casing() {
        //#if MC>=12001
        //$$ return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL);
        //#else
        return BlockBehaviour.Properties.of(Material.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL);
        //#endif
    }

    private static BlockBehaviour.Properties machine() {
        return casing().noOcclusion();
    }

    /** One stack of every loaded pattern. */
    public static void allCores(Consumer<ItemStack> out) {
        for (Pattern b : Patterns.all()) out.accept(CoreData.of(b.id()).toStack());
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        //#if MC>=12001
        //$$ TABS.register(bus);
        //#endif
        //#if MC>=12100
        //$$ bus.addListener((RegisterCapabilitiesEvent e) -> {
        //$$     for (Supplier<? extends BlockEntityType<? extends MachineBlockEntity>> type : List.of(FABRICATOR_BE, DYNAMO_BE, SYNTHESIZER_BE, COLLECTOR_BE, SCANNER_BE, CONDENSER_BE, REACTOR_BE, COMPACTOR_BE)) {
        //$$         e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (be, side) -> be.automation);
        //$$         e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type.get(), (be, side) -> be.tanks.length == 0 ? null : be.fluids);
        //$$         e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type.get(), (be, side) -> be.maxEnergy == 0 ? null : be.power);
        //$$     }
        //$$ });
        //#endif
    }
}
