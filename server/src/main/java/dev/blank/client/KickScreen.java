package dev.blank.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

public class KickScreen extends Screen {
    public KickScreen() { super(Component.literal("Connection Lost")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Back to server list"),
                        b -> minecraft.setScreen(new JoinMultiplayerScreen(new TitleScreen())))
                .bounds(width / 2 - 100, height / 2 + 45, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title, width / 2, height / 2 - 50, 0xAAAAAA);
        g.drawCenteredString(font, "Failed to load PLAYER: 1 copy already in use", width / 2, height / 2 - 20, 0xFFFFFF);
        g.drawCenteredString(font, "mirror.bind() returned someone else", width / 2, height / 2 - 6, 0xFFFFFF);
        g.drawCenteredString(font, "you left. you are still here.", width / 2, height / 2 + 16, 0x553333);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
