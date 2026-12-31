package com.thefarawaydev.ergon.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Turns Ergon machines, or takes them down while sneaking. */
public class WrenchItem extends HintItem {
    public WrenchItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (!(state.getBlock() instanceof MachineBlock)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player != null && player.isSecondaryUseActive()) level.destroyBlock(pos, true, player);
            else level.setBlockAndUpdate(pos, state.setValue(MachineBlock.FACING, Rotation.CLOCKWISE_90.rotate(state.getValue(MachineBlock.FACING))));
        }
        return InteractionResult.SUCCESS;
    }
}
