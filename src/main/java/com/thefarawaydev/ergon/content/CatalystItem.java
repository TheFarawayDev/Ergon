package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.Tier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Speeds up fabricators and lets the Synthesis Chamber reach higher tiers. */
public class CatalystItem extends HintItem {
    public final int strength;
    public final float speed;

    public CatalystItem(Properties p, int strength, float speed) {
        super(p);
        this.strength = strength;
        this.speed = speed;
    }

    /** 0 = not a catalyst, 1 = redstone and the like, 2 to 4 = Ergon's own. Reaches one tier higher than this. */
    public static int strength(ItemStack stack) {
        if (stack.getItem() instanceof CatalystItem c) return c.strength;
        return stack.is(Compat.itemTag(Compat.id("basic_catalyst"))) ? 1 : 0;
    }

    @Override
    protected Component hint() {
        return Compat.tr("tooltip.ergon.catalyst", Math.round((speed - 1) * 100), Tier.of(strength + 1).title());
    }
}
