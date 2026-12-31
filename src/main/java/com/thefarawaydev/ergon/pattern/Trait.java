package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** A quirk that sometimes appears during synthesis and can be passed on. A core has one at most. */
public enum Trait {
    NONE(1, 1, 1, 0, 1, 0, 1),
    OVERCLOCKED(1.5, 2, 1, 0, 1, 0, 1),
    FRUGAL(1, 0.5, 1, 0, 1, 0, 1),
    BOUNTIFUL(0.9, 1, 1.5, 0, 1, 0, 1),
    FORTUNATE(1, 1, 1, 0.15, 1, 0, 1),
    RADIANT(1, 1, 1, 0, 1.5, 0, 1),
    HARMONIC(1, 1, 1, 0, 1, 0.1, 1),
    PERPETUAL(1, 1, 1, 0, 1, 0, 3);

    public final String id = name().toLowerCase(Locale.ROOT);
    /** Multipliers, except {@code luck} and {@code synthesis}, which are added to a chance. */
    public final double speed, power, output, luck, reactor, synthesis, catalysts;

    Trait(double speed, double power, double output, double luck, double reactor, double synthesis, double catalysts) {
        this.speed = speed;
        this.power = power;
        this.output = output;
        this.luck = luck;
        this.reactor = reactor;
        this.synthesis = synthesis;
        this.catalysts = catalysts;
    }

    public static Trait byId(String id) {
        for (Trait t : values()) if (t.id.equals(id)) return t;
        return NONE;
    }

    public MutableComponent title() {
        return Compat.tr("trait.ergon." + id);
    }

    public MutableComponent description() {
        return Compat.tr("trait.ergon." + id + ".hint");
    }
}
