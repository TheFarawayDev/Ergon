package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;

/** The six things a core can be good at, each rated 1 to 10. */
public enum Stat {
    /** Shorter runs, up to twice as fast. */
    SPEED(ChatFormatting.AQUA),
    /** More per run, up to three times as much. */
    OUTPUT(ChatFormatting.GREEN),
    /** Less power and longer-lasting catalysts, up to half and more than triple. */
    EFFICIENCY(ChatFormatting.YELLOW),
    /** Runs that count double, and more crystals. */
    LUCK(ChatFormatting.LIGHT_PURPLE),
    /** More power from a Core Reactor, up to three times as much. */
    POTENCY(ChatFormatting.RED),
    /** Better odds in the Synthesis Chamber. */
    STABILITY(ChatFormatting.BLUE);

    public static final int MAX = 10;
    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    public final ChatFormatting color;

    Stat(ChatFormatting color) {
        this.color = color;
    }

    public MutableComponent title() {
        return Compat.tr("stat.ergon." + id);
    }
}
