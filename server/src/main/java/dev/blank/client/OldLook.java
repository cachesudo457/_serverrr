package dev.blank.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Turns on old texture packs for a while, then puts your choice back. Uses the built-in
 * Programmer Art, plus Golden Days Base and Alpha if they are in the resourcepacks folder.
 */
public final class OldLook {
    private static final List<String> added = new ArrayList<>();   // only what we switched on
    public static boolean active;

    /** Ticks left of the black screen that hides the texture swap. */
    private static int curtain;
    private static boolean switchingOn;
    private static String words = "";

    public static boolean blackedOut() { return curtain > 0; }

    static void begin(boolean on, String text) {
        switchingOn = on;
        words = text;
        curtain = 100;                                   // five seconds, longer if loading is slow
        Minecraft.getInstance().setScreen(null);
    }

    static void tick(Minecraft mc) {
        if (mc.level == null) {                          // left the world: no show, just undo
            curtain = 0;
            off(mc);
            return;
        }
        if (curtain == 0) return;
        if (curtain == 90) {                             // the screen is black by now
            if (switchingOn) on(mc);
            else off(mc);
        }
        if (curtain > 1 || mc.getOverlay() == null) curtain--;
    }

    public static void draw(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 3000);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
        g.drawCenteredString(Minecraft.getInstance().font, words, g.guiWidth() / 2, g.guiHeight() / 2 - 4, 0xFFFFFF);
        g.pose().popPose();
    }

    static void on(Minecraft mc) {
        if (active) return;
        active = true;
        var packs = mc.getResourcePackRepository();
        packs.reload();
        add(mc, "programmer_art");
        for (String part : new String[] { "base", "alpha" }) {       // order matters: alpha goes on top
            for (String id : List.copyOf(packs.getAvailableIds())) {
                String name = id.toLowerCase();
                if (name.contains("golden") && name.contains("days") && name.contains(part)) {
                    add(mc, id);
                    break;
                }
            }
        }
        if (!added.isEmpty()) mc.reloadResourcePacks();
    }

    static void off(Minecraft mc) {
        if (!active) return;
        active = false;
        if (added.isEmpty()) return;
        added.forEach(mc.getResourcePackRepository()::removePack);
        added.clear();
        mc.reloadResourcePacks();
    }

    private static void add(Minecraft mc, String id) {
        if (mc.getResourcePackRepository().addPack(id)) added.add(id);
    }
}
