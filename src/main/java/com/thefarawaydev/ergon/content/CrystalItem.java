package com.thefarawaydev.ergon.content;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.Tier;
import net.minecraft.network.chat.Component;

/** Grows now and then in fabricators running cores of its tier; needed to reach the next one. */
public class CrystalItem extends HintItem {
    private final Tier tier;

    public CrystalItem(Properties p, Tier tier) {
        super(p);
        this.tier = tier;
    }

    @Override
    protected Component hint() {
        return Compat.tr("tooltip.ergon.crystal", tier.title());
    }
}
