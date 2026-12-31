package com.thefarawaydev.ergon.client;

import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Product;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Core colours. Imprinted cores take theirs from the texture of whatever they make, so any mod's items work. */
public final class CoreColors {
    private static final Map<String, int[]> SAMPLED = new HashMap<>();

    private CoreColors() {}

    /** @return {crystal, etching} as 0xRRGGBB */
    public static int[] of(CoreData core) {
        if (core.imprint() != null) return SAMPLED.computeIfAbsent(core.imprint(), CoreColors::sample);
        Pattern pattern = core.pattern();
        return pattern == null ? new int[]{0xFFFFFF, 0xBBBBBB} : new int[]{pattern.primary(), pattern.accent()};
    }

    public static int style(CoreData core) {
        if (core.imprint() != null) return 3;
        Pattern pattern = core.pattern();
        return pattern == null ? 0 : pattern.style();
    }

    private static int[] sample(String imprint) {
        Product product = Product.imprint(imprint);
        if (product == null) return new int[]{0xFFFFFF, 0xBBBBBB};
        TextureAtlasSprite sprite;
        int tint = 0xFFFFFF;
        if (product.isFluid()) {
            sprite = Gfx.fluidSprite(product.asFluid());
            tint = Gfx.fluidColor(product.asFluid()) & 0xFFFFFF;
        } else {
            ItemStack stack = new ItemStack(product.asItem());
            sprite = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(stack).getParticleIcon();
        }
        //#if MC>=12001
        //$$ int w = sprite.contents().width(), h = sprite.contents().height();
        //#else
        int w = sprite.getWidth(), h = sprite.getHeight();
        //#endif
        // Split the pixels at their average brightness: the bright half colours the crystal, the dark half the etching.
        long[] sum = new long[4], light = new long[4], dark = new long[4];
        for (int pass = 0; pass < 2; pass++) {
            long middle = sum[3] == 0 ? 0 : (sum[0] + sum[1] + sum[2]) / sum[3];
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    int abgr = sprite.getPixelRGBA(0, x, y);
                    if (abgr >>> 24 < 128) continue;
                    int r = abgr & 255, g = abgr >> 8 & 255, b = abgr >> 16 & 255;
                    add(pass == 0 ? sum : r + g + b >= middle ? light : dark, r, g, b);
                }
            }
        }
        if (dark[3] == 0) System.arraycopy(light, 0, dark, 0, 4);
        return new int[]{multiply(average(light), tint), multiply(average(dark), tint)};
    }

    private static void add(long[] to, int r, int g, int b) {
        to[0] += r;
        to[1] += g;
        to[2] += b;
        to[3]++;
    }

    private static int average(long[] c) {
        return c[3] == 0 ? 0xFFFFFF : (int) (c[0] / c[3]) << 16 | (int) (c[1] / c[3]) << 8 | (int) (c[2] / c[3]);
    }

    private static int multiply(int a, int b) {
        return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
    }
}
