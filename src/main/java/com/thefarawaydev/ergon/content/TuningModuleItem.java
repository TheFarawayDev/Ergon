package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Stat;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Raises one stat of the core in the other hand by a point, or all of them. */
public class TuningModuleItem extends HintItem {
    @Nullable
    private final Stat stat;

    /** @param stat null for the module that raises everything */
    public TuningModuleItem(Properties p, @Nullable Stat stat) {
        super(p);
        this.stat = stat;
    }

    @Override
    protected Component hint() {
        return stat == null ? super.hint() : Compat.tr("tooltip.ergon.module", stat.title().withStyle(stat.color));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack module = player.getItemInHand(hand);
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack cores = player.getItemInHand(other);
        if (!(cores.getItem() instanceof CoreItem) || CoreData.of(cores).isBlank()) return InteractionResultHolder.pass(module);
        CoreData core = CoreData.of(cores);
        if (core.tuned(stat).equals(core)) {
            if (!level.isClientSide) player.displayClientMessage(Compat.tr("message.ergon.perfect"), true);
            return InteractionResultHolder.fail(module);
        }
        if (!level.isClientSide) {
            ItemStack tuned = core.tuned(stat).toStack();
            cores.shrink(1); // one core per module, even from a stack
            if (!player.getAbilities().instabuild) module.shrink(1);
            if (cores.isEmpty()) player.setItemInHand(other, tuned);
            else if (!player.getInventory().add(tuned)) player.drop(tuned, false);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.6F);
        }
        return InteractionResultHolder.success(module);
    }
}
