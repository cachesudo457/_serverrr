package dev.blank.client;

import dev.blank.Bridge;
import dev.blank.Blank;
import dev.blank.State;
import net.minecraft.CrashReport;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

@EventBusSubscriber(modid = Blank.ID, value = Dist.CLIENT)
public final class ClientGame {
    private static final ResourceLocation FACE =
            ResourceLocation.fromNamespaceAndPath(Blank.ID, "textures/face.png");
    private static int glitch, face, silence;

    @SubscribeEvent
    static void screen(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof JoinMultiplayerScreen screen)) return;
        for (var child : event.getListenersList()) {
            if (child instanceof ServerSelectionList list)   // make room above the real servers
                list.setRectangle(screen.width, screen.height - 64 - 70, 0, 70);
        }
        event.addListener(new ServerRow(screen.width / 2 - 152, 32));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (glitch > 0) glitch--;
        if (face > 0) face--;
        if (silence > 0) silence--;
        OldLook.tick(mc);
        Bridge.Event e;
        while ((e = Bridge.EVENTS.poll()) != null) {
            switch (e) {
                case GLITCH -> glitch = 12;
                case FACE -> face = 50;
                case TITLE_WRONG -> mc.getWindow().setTitle("Minecraft* 1.21.1 - Multiplayer (1 of you)");
                case OLD_ON -> OldLook.begin(true, "how @bout a bl*77s from the p@sT");
                case OLD_RESUME -> OldLook.begin(true, "");
                case OLD_OFF -> OldLook.begin(false, "back to the pr3sent. did u m!ss it?");
                case SILENCE -> {                       // every other sound in the world stops
                    silence = 300;
                    mc.getSoundManager().stop();
                }
                case SLOT -> {                          // your hand moves on its own
                    if (mc.player != null)
                        mc.player.getInventory().selected = (mc.player.getInventory().selected + 1) % 9;
                }
                case TOAST -> SystemToast.add(mc.getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                        Component.literal("Advancement Made!"), Component.literal("Not Alone"));
                case KICK, BAN -> leave(mc, e == Bridge.Event.BAN);
            }
        }
    }

    @SubscribeEvent
    static void hush(PlaySoundEvent event) {
        if (silence > 0 && event.getSound() != null
                && !event.getSound().getLocation().getNamespace().equals(Blank.ID))
            event.setSound(null);
    }

    @SubscribeEvent
    static void pause(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getScreen() instanceof PauseScreen) || State.stage < 2 || State.stage > 7) return;
        var server = mc.getSingleplayerServer();
        if (server == null || !server.getWorldData().getLevelName().equals(State.WORLD)) return;
        event.getGuiGraphics().drawCenteredString(mc.font, "you can't pause the other player",
                event.getScreen().width / 2, event.getScreen().height - 20, 0x666666);
    }

    private static void leave(Minecraft mc, boolean ban) {
        if (mc.level == null) return;
        mc.level.disconnect();
        mc.disconnect(ban ? new BanScreen() : new KickScreen());   // waits until the world is saved
        if (!ban && State.realCrash) {
            State.save();
            CrashReport report = CrashReport.forThrowable(
                    new IllegalStateException("Failed to load PLAYER: 1 copy already in use"),
                    "come back");
            report.addCategory("⠀")
                    .setDetail("Note", "This crash is on purpose (from a horror mod). Your world was saved.")
                    .setDetail("Players in this game", "2");
            mc.delayCrash(report);
        }
    }

    @SubscribeEvent
    static void overlay(RenderGuiEvent.Post event) {
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && OldLook.active)
            g.drawString(mc.font, "Minecraft Alpha v1.2.6", 2, 2, 0xFFFFFF);
        if (glitch > 0) {
            Random r = new Random(glitch / 3);   // changes slowly on purpose: no strobing
            for (int i = 0; i < 9; i++) {
                int y = r.nextInt(h), x = r.nextInt(w);
                g.fill(x, y, x + 40 + r.nextInt(w / 2), y + 1 + r.nextInt(5), 0x90000000 | r.nextInt(0xFFFFFF));
            }
        }
        if (face > 0) {
            int size = h + (50 - face) * 3;      // slowly leans closer
            g.blit(FACE, (w - size) / 2, (h - size) / 2, 0, 0, size, size, size, size);
        }
        if (OldLook.blackedOut()) OldLook.draw(g);
    }
}
