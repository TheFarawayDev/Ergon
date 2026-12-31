package com.thefarawaydev.ergon.devtest;

import com.mojang.logging.LogUtils;
import com.thefarawaydev.ergon.content.MachineBlockEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
//#if MC>=12100
//$$ import net.neoforged.neoforge.client.event.ClientTickEvent;
//#else
import net.minecraftforge.event.TickEvent;
//#endif

/**
 * Plays through Ergon without a person: makes a world, runs {@link Checks}, photographs the machines and screens,
 * then quits. Not part of the released jar. Run with: gradlew :1.18.2:runDevtest
 */
@Mod("ergondevtest")
public class DevTest {
    static final Logger LOG = LogUtils.getLogger();
    private int step, wait = 40;

    public DevTest() {
        //#if MC>=12100
        //$$ NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        //#else
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) tick();
        });
        //#endif
    }

    private void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (wait-- > 0) return;
        wait = 10;
        try {
            if (mc.level == null) menu(mc);
            else if (mc.player != null && mc.getSingleplayerServer() != null) world(mc);
        } catch (Exception e) {
            LOG.error("[TEST] FAIL crashed at step {}", step, e);
            mc.stop();
        }
    }

    private void menu(Minecraft mc) {
        if (mc.screen instanceof TitleScreen) {
            //#if MC>=11900
            //$$ CreateWorldScreen.openFresh(mc, mc.screen);
            //#else
            mc.setScreen(CreateWorldScreen.createFresh(mc.screen));
            //#endif
        } else if (mc.screen instanceof CreateWorldScreen) {
            press(mc.screen, "selectWorld.create");
            wait = 60;
        } else if (mc.screen != null) {
            LOG.info("[TEST] waiting on {}", mc.screen.getClass().getSimpleName());
            if (mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen) {
                LOG.error("[TEST] FAIL disconnected");
                mc.stop();
            }
            if (mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen")) mc.screen.onClose();
            press(mc.screen, "selectWorld.backupJoinSkipButton");
            press(mc.screen, "gui.proceed");
        }
    }

    private static void press(Screen screen, String key) {
        String text = net.minecraft.client.resources.language.I18n.get(key);
        screen.children().stream().filter(c -> c instanceof Button b && b.getMessage().getString().equals(text)).findFirst().ifPresent(b -> ((Button) b).onPress());
    }

    private void world(Minecraft mc) {
        ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
        BlockPos o = Checks.ORIGIN;
        LOG.info("[TEST] step {}", step);
        switch (step++) {
            case 0 -> {
                mc.options.pauseOnLostFocus = false;
                mc.options.hideGui = true;
                run(mc, () -> {
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.teleportTo(o.getX(), o.getY() + 2, o.getZ());
                });
                wait = 2;
            }
            case 1 -> {
                if (!Checks.ready(sp)) { // items dropped in a chunk that isn't running yet can't be seen
                    LOG.info("[TEST] waiting on chunks");
                    step--;
                    return;
                }
                run(mc, () -> Checks.run(sp));
                wait = 40;
            }
            case 2 -> {
                run(mc, () -> Checks.scene(sp));
                look(mc, sp, 7.5, 5.2, 11.5, 180, 36);
                wait = 80;
            }
            case 3 -> shot(mc, "1_overview");
            case 4 -> look(mc, sp, 4.5, 2.2, 5.6, 180, 30);
            case 5 -> shot(mc, "2_fabricators");
            case 6 -> look(mc, sp, 12.5, 1.9, 4.8, 180, 28);
            case 7 -> shot(mc, "3_machines");
            case 8 -> look(mc, sp, 4.5, 2.2, 9.8, 180, 30);
            case 9 -> shot(mc, "4_dynamos");
            case 10 -> open(mc, sp, o.offset(6, 0, 2));
            case 11 -> shot(mc, "5_gui_fabricator");
            case 12 -> open(mc, sp, o.offset(10, 0, 2));
            case 13 -> shot(mc, "6_gui_synthesis");
            case 14 -> open(mc, sp, o.offset(14, 0, 2));
            case 15 -> shot(mc, "7_gui_collector");
            case 16 -> open(mc, sp, o.offset(12, 0, 2));
            case 17 -> shot(mc, "8_gui_scanner");
            case 18 -> open(mc, sp, o.offset(10, 0, 6));
            case 19 -> shot(mc, "9_gui_condenser");
            case 20 -> open(mc, sp, o.offset(12, 0, 6));
            case 21 -> shot(mc, "10_gui_reactor");
            case 22 -> open(mc, sp, o.offset(14, 0, 6));
            case 23 -> shot(mc, "11_gui_compactor");
            case 24 -> {
                mc.player.closeContainer();
                look(mc, sp, 12.5, 1.9, 8.8, 180, 28);
            }
            case 25 -> {
                shot(mc, "12_new_machines");
                run(mc, () -> Checks.fillInventory(sp));
                run(mc, () -> sp.setGameMode(GameType.SURVIVAL));
                wait = 20;
            }
            case 26 -> mc.setScreen(new InventoryScreen(mc.player));
            case 27 -> {
                shot(mc, "13_items");
                wait = 20;
            }
            case 28 -> {
                // The mouse rests on the middle of the screen, which is this slot: photograph a tuned core's tooltip.
                run(mc, () -> {
                    sp.getInventory().setItem(13, Checks.tunedCore());
                    sp.inventoryMenu.broadcastChanges();
                });
                wait = 20;
            }
            case 29 -> {
                shot(mc, "14_tooltip");
                wait = 20;
            }
            case 30, 32, 34, 36 -> {
                String page = List.of("fabricating", "synthesis", "condensing", "foundation").get((step - 30) / 2);
                if (net.minecraftforge.fml.ModList.get().isLoaded("jei") || net.minecraftforge.fml.ModList.get().isLoaded("roughlyenoughitems")) {
                    try {
                        LOG.info("[TEST] {} recipe page {}", DevJei.show(page) ? "PASS" : "FAIL", page);
                    } catch (Throwable t) {
                        LOG.error("[TEST] FAIL recipe page {}", page, t);
                    }
                }
                wait = 30;
            }
            case 31, 33, 35, 37 -> shot(mc, "15_page_" + (step - 29) / 2);
            default -> {
                LOG.info("[TEST] finished");
                mc.stop();
                wait = 10000;
            }
        }
    }

    private static void run(Minecraft mc, Runnable r) {
        mc.getSingleplayerServer().execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                LOG.error("[TEST] FAIL server step crashed", t);
            }
        });
    }

    private void look(Minecraft mc, ServerPlayer sp, double x, double y, double z, float yaw, float pitch) {
        BlockPos o = Checks.ORIGIN;
        run(mc, () -> sp.connection.teleport(o.getX() + x, o.getY() + y - 1.2, o.getZ() + z, yaw, pitch));
        wait = 20;
    }

    private void open(Minecraft mc, ServerPlayer sp, BlockPos pos) {
        if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        run(mc, () -> sp.connection.teleport(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 2.5, 180, 40));
        run(mc, () -> {
            if (Checks.levelOf(sp).getBlockEntity(pos) instanceof MachineBlockEntity m) com.thefarawaydev.ergon.content.MachineBlock.open(sp, m);
        });
        wait = 25;
    }

    private static void shot(Minecraft mc, String name) {
        if (name.contains("_gui_")) LOG.info("[TEST] {} window open: {}", mc.screen instanceof com.thefarawaydev.ergon.client.MachineScreen ? "PASS" : "FAIL", name);
        java.io.File file = new java.io.File(mc.gameDirectory, "screenshots/" + name + ".png");
        file.delete();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> {});
    }
}
