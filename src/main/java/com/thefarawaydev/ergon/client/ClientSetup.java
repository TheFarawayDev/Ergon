package com.thefarawaydev.ergon.client;

import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.content.ModContent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
//#if MC>=11900
//$$ import net.minecraftforge.client.event.RegisterColorHandlersEvent;
//#else
import net.minecraftforge.client.event.ColorHandlerEvent;
//#endif
//#if MC>=12100
//$$ import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//#else
import net.minecraft.client.gui.screens.MenuScreens;
//#endif

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(ModContent.FABRICATOR_BE.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(ModContent.SYNTHESIZER_BE.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(ModContent.SCANNER_BE.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(ModContent.CONDENSER_BE.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(ModContent.REACTOR_BE.get(), MachineRenderer::new);
        });
        //#if MC>=11900
        //$$ bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register(ClientSetup::tint, ModContent.CORE.get()));
        //#else
        bus.addListener((ColorHandlerEvent.Item e) -> e.getItemColors().register(ClientSetup::tint, ModContent.CORE.get()));
        //#endif
        //#if MC>=12100
        //$$ bus.addListener((RegisterMenuScreensEvent e) -> e.register(ModContent.MENU.get(), MachineScreen::new));
        //#endif
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            //#if MC<12100
            MenuScreens.register(ModContent.MENU.get(), MachineScreen::new);
            //#endif
            ItemProperties.register(ModContent.CORE.get(), Compat.id("style"), (stack, level, entity, seed) -> CoreColors.style(CoreData.of(stack)) / 4F);
        }));
    }

    /** Item layers: 0 crystal, 1 etching, 2 frame (never tinted), 3 contacts in the tier's colour. */
    private static int tint(ItemStack stack, int layer) {
        CoreData core = CoreData.of(stack);
        if (layer == 3) return 0xFF000000 | (core.pattern() == null ? 0xFFFFFF : core.pattern().tier().rgb);
        return layer > 1 ? -1 : 0xFF000000 | CoreColors.of(core)[layer];
    }
}
