package com.thefarawaydev.ergon;

import com.mojang.logging.LogUtils;
import com.thefarawaydev.ergon.pattern.Patterns;
import com.thefarawaydev.ergon.client.ClientSetup;
import com.thefarawaydev.ergon.content.ModContent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;
//#if MC>=12100
//$$ import net.neoforged.fml.ModContainer;
//$$ import net.neoforged.fml.loading.FMLEnvironment;
//#else
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
//#endif

/** Ergon (ἔργον, "work"): powered machines that fabricate resources from pattern cores. By TheFarawayDev. */
@Mod(Ergon.MODID)
public class Ergon {
    public static final String MODID = "ergon";
    public static final Logger LOG = LogUtils.getLogger();

    //#if MC>=12100
    //$$ public Ergon(IEventBus bus, ModContainer container) {
    //$$     container.registerConfig(ModConfig.Type.COMMON, ErgonConfig.SPEC);
    //$$     IEventBus game = NeoForge.EVENT_BUS;
    //#else
    public Ergon() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ErgonConfig.SPEC);
        IEventBus game = MinecraftForge.EVENT_BUS;
        //#endif
        ModContent.register(bus);
        Network.register(bus);

        game.addListener((AddReloadListenerEvent e) -> e.addListener(new Patterns()));
        game.addListener((TagsUpdatedEvent e) -> {
            if (e.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) Patterns.resolve();
        });
        game.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() != null) Network.sendPatterns(e.getPlayer());
            else e.getPlayerList().getPlayers().forEach(Network::sendPatterns);
        });
        if (FMLEnvironment.dist == Dist.CLIENT) ClientSetup.init(bus);
    }
}
