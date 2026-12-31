package com.thefarawaydev.ergon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.content.Layout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
//#if MC>=12001
//$$ import net.minecraft.client.gui.GuiGraphics;
//#else
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
//#endif
//#if MC>=11900
//$$ import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
//#endif

/** Drawing helpers for Ergon screens and recipe pages. All parts come from textures/gui/widgets.png. */
public final class Gfx {
    private static final ResourceLocation WIDGETS = Compat.id("textures/gui/widgets.png");

    //#if MC>=12001
    //$$ private final GuiGraphics g;
    //$$
    //$$ public Gfx(GuiGraphics g) {
    //$$     this.g = g;
    //$$ }
    //$$
    //$$ public void blit(int x, int y, int u, int v, int w, int h) {
    //$$     RenderSystem.enableBlend();
    //$$     g.blit(WIDGETS, x, y, u, v, w, h);
    //$$ }
    //$$
    //$$ public void text(Component text, int x, int y, int color) {
    //$$     g.drawString(Minecraft.getInstance().font, text, x, y, color, false);
    //$$ }
    //$$
    //$$ private void sprite(TextureAtlasSprite sprite, int x, int y, int color) {
    //$$     g.blit(x, y, 0, 16, 16, sprite, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
    //$$ }
    //$$
    //$$ private void clip(int x, int y, int w, int h, Runnable draw) {
    //$$     g.enableScissor(x, y, x + w, y + h);
    //$$     draw.run();
    //$$     g.disableScissor();
    //$$ }
    //#else
    private final PoseStack g;

    public Gfx(PoseStack g) {
        this.g = g;
    }

    public void blit(int x, int y, int u, int v, int w, int h) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, WIDGETS);
        RenderSystem.enableBlend();
        GuiComponent.blit(g, x, y, 0, u, v, w, h, 256, 256);
    }

    public void text(Component text, int x, int y, int color) {
        Minecraft.getInstance().font.draw(g, text, x, y, color);
    }

    private void sprite(TextureAtlasSprite sprite, int x, int y, int color) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.setShaderColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        GuiComponent.blit(g, x, y, 0, 16, 16, sprite);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private void clip(int x, int y, int w, int h, Runnable draw) {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        int bottom = Minecraft.getInstance().getWindow().getHeight();
        RenderSystem.enableScissor((int) (x * scale), (int) (bottom - (y + h) * scale), (int) (w * scale), (int) (h * scale));
        draw.run();
        RenderSystem.disableScissor();
    }
    //#endif

    /** Stretches the 12x12 panel at (0,0): 4px corners, repeated edges. */
    public void panel(int x, int y, int w, int h) {
        for (int i = 0; i < w; i += 4) {
            int u = i == 0 ? 0 : i + 4 >= w ? 8 : 4, dx = Math.min(i, w - 4);
            for (int j = 0; j < h; j += 4) {
                int v = j == 0 ? 0 : j + 4 >= h ? 8 : 4;
                blit(x + dx, y + Math.min(j, h - 4), u, v, 4, 4);
            }
        }
    }

    /** x, y are the item's corner; the frame sits one pixel outside. */
    public void slot(int x, int y, int hint) {
        blit(x - 1, y - 1, 16, 0, 18, 18);
        if (hint != Layout.NO_HINT) blit(x, y, 36 + hint * 16, 0, 16, 16);
    }

    public void arrow(int x, int y, float done) {
        blit(x, y, 0, 24, 24, 17);
        blit(x, y, 24, 24, Math.round(24 * done), 17);
    }

    /** Sunken tank frame, filled from the bottom (or from the left when it's wider than tall). */
    public void tank(int x, int y, int w, int h, Fluid fluid, int amount, int capacity) {
        frame(x - 1, y - 1, w + 2, h + 2);
        if (amount > 0) {
            float full = Math.min(1, amount / (float) capacity);
            boolean wide = w > h;
            int fw = wide ? Math.max(1, Math.round(w * full)) : w, fh = wide ? h : Math.max(1, Math.round(h * full));
            TextureAtlasSprite sprite = fluidSprite(fluid);
            int color = fluidColor(fluid);
            clip(x, y + h - fh, fw, fh, () -> {
                for (int i = 0; i < w; i += 16) for (int j = h; j > 0; j -= 16) sprite(sprite, x + i, y + j - 16, color);
            });
        }
        if (h > w) for (int i = 1; i < 4; i++) blit(x, y + h * i / 4, 0, 44, i == 2 ? 7 : 4, 1);
    }

    /** Sunken bar that fills with red light from the bottom. */
    public void energy(int x, int y, int w, int h, int amount, int capacity) {
        frame(x - 1, y - 1, w + 2, h + 2);
        int full = capacity <= 0 ? 0 : (int) Math.ceil(h * (double) amount / capacity);
        for (int i = 0; i < w; i += 8) blit(x + i, y + h - full, 64 + (w - i <= 8 ? 8 - Math.min(8, w - i) : 0), 24 + 52 - full, Math.min(8, w - i), full);
    }

    public void flame(int x, int y, float left) {
        blit(x, y, 0, 48, 14, 14);
        int lit = (int) Math.ceil(14 * left);
        blit(x, y + 14 - lit, 14, 62 - lit, 14, lit);
    }

    /** A 12x12 switch: raised when off, pressed and lit when on. */
    public void option(int x, int y, int option, boolean on) {
        blit(x, y, option * 12, on ? 92 : 80, 12, 12);
    }

    public void info(int x, int y) {
        blit(x, y, 48, 80, 12, 12);
    }

    private void frame(int x, int y, int w, int h) {
        // Built from the slot texture: dark top/left, light bottom/right, grey middle.
        for (int i = 0; i < w; i += 9) {
            for (int j = 0; j < h; j += 9) {
                int pw = Math.min(9, w - i), ph = Math.min(9, h - j);
                boolean right = i + pw >= w, bottom = j + ph >= h;
                blit(x + i, y + j, 16 + (right ? 18 - pw : i == 0 ? 0 : 4), bottom ? 18 - ph : j == 0 ? 0 : 4, pw, ph);
            }
        }
    }

    public static TextureAtlasSprite fluidSprite(Fluid fluid) {
        FluidStack stack = new FluidStack(fluid, 1000);
        //#if MC>=11900
        //$$ ResourceLocation still = IClientFluidTypeExtensions.of(fluid).getStillTexture(stack);
        //#else
        ResourceLocation still = fluid.getAttributes().getStillTexture(stack);
        //#endif
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
    }

    public static int fluidColor(Fluid fluid) {
        FluidStack stack = new FluidStack(fluid, 1000);
        //#if MC>=11900
        //$$ return IClientFluidTypeExtensions.of(fluid).getTintColor(stack);
        //#else
        return fluid.getAttributes().getColor(stack);
        //#endif
    }
}
