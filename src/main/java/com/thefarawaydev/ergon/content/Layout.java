package com.thefarawaydev.ergon.content;

import java.util.ArrayList;
import java.util.List;

/** Where a machine's slots, tanks, energy bar and progress arrow sit on its screen. Slots are added in inventory order. */
public final class Layout {
    public static final int NO_HINT = -1, HINT_CORE = 0, HINT_CATALYST = 1, HINT_SAMPLE = 2, HINT_BLANK = 3;

    public record SlotAt(int x, int y, boolean output, int hint) {}

    /** Switches a player can flip. The number is the bit in a machine's options and the icon in widgets.png. */
    public static final int COMPACT = 0, EJECT = 1, UNPACK = 2, RESET = 3;

    public record TankAt(int x, int y, int w, int h) {}

    public final int height;
    public final List<SlotAt> slots = new ArrayList<>();
    public final List<TankAt> tanks = new ArrayList<>();
    /** Buttons along the title bar, right to left. */
    public final List<Integer> options = new ArrayList<>();
    public int infoX = -1, infoY;
    public int arrowX = -1, arrowY, flameX = -1, flameY;
    /** The energy bar, or null for machines without power. */
    public TankAt energy;

    public Layout(int height) {
        this.height = height;
    }

    public Layout input(int x, int y, int hint) {
        slots.add(new SlotAt(x, y, false, hint));
        return this;
    }

    public Layout outputs(int x, int y, int columns, int rows) {
        return grid(x, y, columns, rows, true);
    }

    public Layout grid(int x, int y, int columns, int rows, boolean output) {
        for (int r = 0; r < rows; r++) for (int c = 0; c < columns; c++) slots.add(new SlotAt(x + c * 18, y + r * 18, output, NO_HINT));
        return this;
    }

    public Layout tank(int x, int y, int w, int h) {
        tanks.add(new TankAt(x, y, w, h));
        return this;
    }

    public Layout energy(int x, int y, int w, int h) {
        energy = new TankAt(x, y, w, h);
        return this;
    }

    public Layout flame(int x, int y) {
        flameX = x;
        flameY = y;
        return this;
    }

    public Layout arrow(int x, int y) {
        arrowX = x;
        arrowY = y;
        return this;
    }

    public Layout options(int... bits) {
        for (int b : bits) options.add(b);
        return this;
    }

    /** Where button number {@code index} sits; buttons are 12 by 12. */
    public int optionX(int index) {
        return 176 - 7 - 12 - index * 14;
    }

    /** A small "i" that shows the machine's status when pointed at. */
    public Layout info(int x, int y) {
        infoX = x;
        infoY = y;
        return this;
    }
}
