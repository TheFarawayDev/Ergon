package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.menu.MachineMenu;
import com.thefarawaydev.ergon.pattern.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;
//#if MC>=12100
//$$ import com.mojang.serialization.MapCodec;
//$$ import net.minecraft.world.ItemInteractionResult;
//#else
import net.minecraftforge.network.NetworkHooks;
//#endif

/** Every Ergon machine: a block that faces the player, lights up while it runs and opens its machine's screen. */
public class MachineBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final VoxelShape shape;
    private final Tier tier;
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final Supplier<List<Component>> hints;

    /** @param hints tooltip lines, already translated */
    public MachineBlock(Properties p, VoxelShape shape, Tier tier, BiFunction<BlockPos, BlockState, BlockEntity> factory, Supplier<List<Component>> hints) {
        super(p.lightLevel(s -> s.getValue(LIT) ? 7 : 0));
        this.shape = shape;
        this.tier = tier;
        this.factory = factory;
        this.hints = hints;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public static Tier tier(BlockState state) {
        return state.getBlock() instanceof MachineBlock b ? b.tier : Tier.PELOS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    //#if MC>=12100
    //$$ @Override
    //$$ protected MapCodec<? extends BaseEntityBlock> codec() {
    //$$     return MapCodec.unit(this);
    //$$ }
    //#endif

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> {
            if (be instanceof MachineBlockEntity m) m.serverTick((ServerLevel) l);
        };
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof MachineBlockEntity m) {
            m.dropContents();
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity m ? ItemHandlerHelper.calcRedstoneFromInventory(m.items) : 0;
    }

    @Override
    //#if MC>=12100
    //$$ public void appendHoverText(ItemStack stack, Item.TooltipContext level, List<Component> lines, TooltipFlag flag) {
    //#else
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        //#endif
        for (Component c : hints.get()) lines.add(c.copy().withStyle(ChatFormatting.GRAY));
    }

    /** Buckets first, then cores straight from the hand. */
    private static boolean useItem(Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) return false;
        ItemStack held = player.getItemInHand(hand);
        if (machine.tanks.length > 0 && FluidUtil.getFluidHandler(held).isPresent())
            return level.isClientSide || FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
        if (!(held.getItem() instanceof CoreItem) || machine instanceof CollectorBlockEntity) return false;
        for (int i = 0; i < machine.items.getSlots(); i++) {
            ItemStack left = machine.items.insertItem(i, held, level.isClientSide);
            if (left.getCount() == held.getCount()) continue;
            if (!level.isClientSide) player.setItemInHand(hand, left);
            return true;
        }
        return false;
    }

    public static void open(ServerPlayer player, MachineBlockEntity machine) {
        //#if MC>=12100
        //$$ player.openMenu(machine, buf -> MachineMenu.write(buf, machine));
        //#elseif MC>=11900
        //$$ NetworkHooks.openScreen(player, machine, buf -> MachineMenu.write(buf, machine));
        //#else
        NetworkHooks.openGui(player, machine, buf -> MachineMenu.write(buf, machine));
        //#endif
    }

    //#if MC>=12100
    //$$ @Override
    //$$ protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    //$$     if (stack.getItem() instanceof WrenchItem) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    //$$     return useItem(level, pos, player, hand, hit) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    //$$ }
    //$$
    //$$ @Override
    //$$ protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    //$$     if (level.getBlockEntity(pos) instanceof MachineBlockEntity m && player instanceof ServerPlayer sp) open(sp, m);
    //$$     return InteractionResult.sidedSuccess(level.isClientSide);
    //$$ }
    //#else
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof WrenchItem) return InteractionResult.PASS; // the wrench takes over
        if (!useItem(level, pos, player, hand, hit) && level.getBlockEntity(pos) instanceof MachineBlockEntity m && player instanceof ServerPlayer sp) open(sp, m);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    //#endif
}
