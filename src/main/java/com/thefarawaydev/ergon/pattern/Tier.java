package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** The five ages of technology, from clay to adamant. */
public enum Tier {
    PELOS("pelos", 1, 1.0F, 40, 0xC2A78E, ChatFormatting.GOLD),
    CHALKOS("chalkos", 2, 1.25F, 160, 0xE58D63, ChatFormatting.RED),
    SIDEROS("sideros", 4, 1.5F, 640, 0xD8D8E0, ChatFormatting.WHITE),
    CHRYSOS("chrysos", 8, 2.0F, 2560, 0xF9D849, ChatFormatting.YELLOW),
    ADAMAS("adamas", 16, 2.5F, 10240, 0x7BE9DE, ChatFormatting.AQUA);

    public final String id;
    /** How many cores a fabricator of this tier runs at once. */
    public final int capacity;
    public final float speed;
    /** What a dynamo of this tier makes, in FE per tick. */
    public final int generation;
    public final int rgb;
    public final ChatFormatting color;

    Tier(String id, int capacity, float speed, int generation, int rgb, ChatFormatting color) {
        this.id = id;
        this.capacity = capacity;
        this.speed = speed;
        this.generation = generation;
        this.rgb = rgb;
        this.color = color;
    }

    public int level() {
        return ordinal() + 1;
    }

    public int tankCapacity() {
        return 8000 * level();
    }

    /** Energy buffer: 20k FE, four times more each tier. */
    public int energyCapacity() {
        return 20_000 << 2 * ordinal();
    }

    public Component title() {
        return Compat.tr("tier.ergon." + id).withStyle(color);
    }

    public static Tier of(int level) {
        return values()[Math.max(1, Math.min(5, level)) - 1];
    }
}
