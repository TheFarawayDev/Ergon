package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Merges two cores onto a Blank Core. The catalyst decides how high a tier they can reach. */
public class SynthesizerBlockEntity extends MachineBlockEntity {
    public static final int A = 0, B = 1, BLANK = 2, CATALYST = 3, CATALYSTS_PER_CORE = 2;

    private CoreData lastA, lastB;

    public SynthesizerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SYNTHESIZER_BE.get(), pos, state, new Layout(166).energy(9, 17, 10, 52)
                .input(30, 24, Layout.HINT_CORE).input(54, 24, Layout.HINT_CORE).input(30, 48, Layout.HINT_BLANK).input(54, 48, Layout.HINT_CATALYST)
                .outputs(118, 17, 2, 3).arrow(82, 35), 0, 200_000);
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
        if (slot == CATALYST) return CatalystItem.strength(stack) > 0;
        return stack.getItem() instanceof CoreItem && CoreData.of(stack).isBlank() == (slot == BLANK);
    }

    @Override
    protected int slotLimit(int slot) {
        return slot == A || slot == B ? 1 : 64;
    }

    @Override
    protected boolean isVisible(int slot) {
        return slot == A || slot == B;
    }

    @Override
    protected boolean work(ServerLevel level) {
        maxProgress = ErgonConfig.SYNTHESIS_TICKS.get();
        Pattern a = pattern(A), b = pattern(B);
        ItemStack catalyst = items.getStackInSlot(CATALYST);
        int maxTier = CatalystItem.strength(catalyst) + 1;
        // The result may copy either core, so the catalyst has to be strong enough for both.
        if (a == null || b == null || a.tier().level() > maxTier || b.tier().level() > maxTier
                || catalyst.getCount() < CATALYSTS_PER_CORE || items.getStackInSlot(BLANK).isEmpty() || !hasRoom()) {
            progress = 0;
            return false;
        }
        CoreData dataA = CoreData.of(items.getStackInSlot(A)), dataB = CoreData.of(items.getStackInSlot(B));
        if (lastA != null && !(lastA.equals(dataA) && lastB.equals(dataB))) progress = 0;
        lastA = dataA;
        lastB = dataB;
        if (!usePower(ErgonConfig.SYNTHESIS_ENERGY.get() * Math.max(a.tier().level(), b.tier().level()))) return false;
        if (++progress < maxProgress) return true;
        progress = 0;
        items.extractItem(CATALYST, CATALYSTS_PER_CORE, false);
        items.extractItem(BLANK, 1, false);
        CoreData made = CoreData.synthesize(dataA, dataB, maxTier, new Random(level.random.nextLong()));
        output(made.toStack(), false);
        return true;
    }

    private Pattern pattern(int slot) {
        return items.getStackInSlot(slot).isEmpty() ? null : CoreData.of(items.getStackInSlot(slot)).pattern();
    }

    private boolean hasRoom() {
        for (int i = 0; i < items.getSlots(); i++) if (isOutput(i) && items.getStackInSlot(i).isEmpty()) return true;
        return false;
    }
}
