package dev.blank.client;

import dev.blank.State;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A normal looking "connecting" screen, while a private local world is opened behind it. */
public class JoiningScreen extends Screen {
    private int ticks;

    public JoiningScreen() { super(Component.literal("Connecting to the server...")); }

    @Override
    public void tick() {
        if (++ticks != 30) return;
        Screen back = new JoinMultiplayerScreen(new TitleScreen());
        if (minecraft.getLevelSource().levelExists(State.WORLD)) {
            minecraft.createWorldOpenFlows().openWorld(State.WORLD, () -> minecraft.setScreen(back));
        } else {
            State.stage = 0;
            State.banUntil = 0;
            State.lastSeen = 0;
            State.saidBlast = false;
            State.oldOn = false;
            State.save();
            LevelSettings settings = new LevelSettings(State.WORLD, GameType.SURVIVAL, false, Difficulty.NORMAL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            minecraft.createWorldOpenFlows().createFreshLevel(State.WORLD, settings,
                    WorldOptions.defaultWithRandomSeed(), WorldPresets::createNormalWorldDimensions, back);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, ticks < 18 ? "Connecting to the server..." : "Logging in...",
                width / 2, height / 2 - 20, 0xFFFFFF);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
