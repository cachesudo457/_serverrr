package dev.blank.client;

import dev.blank.State;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

public class BanScreen extends Screen {
    public BanScreen() { super(Component.literal("You are banned from this server")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Back to server list"),
                        b -> minecraft.setScreen(new JoinMultiplayerScreen(new TitleScreen())))
                .bounds(width / 2 - 100, height / 2 + 45, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        long left = State.banSecondsLeft();
        g.drawCenteredString(font, title, width / 2, height / 2 - 50, 0xFF5555);
        g.drawCenteredString(font, "Reason: come back the die$#34", width / 2, height / 2 - 20, 0xFFFFFF);
        g.drawCenteredString(font, left > 0 ? "Expires in 0:" + String.format("%02d", left) : "it is waiting for you now",
                width / 2, height / 2, 0xAAAAAA);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
