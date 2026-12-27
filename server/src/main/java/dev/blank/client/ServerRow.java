package dev.blank.client;

import dev.blank.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Looks like a server. Is not a server. */
public class ServerRow extends AbstractWidget {
    private static final ResourceLocation ICON =
            ResourceLocation.withDefaultNamespace("textures/misc/unknown_server.png");

    public ServerRow(int x, int y) {
        super(x, y, 305, 36, Component.literal("Minecraft Server"));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        var font = Minecraft.getInstance().font;
        if (isHovered()) g.renderOutline(getX() - 2, getY(), width + 4, height, 0xFF808080);
        g.blit(ICON, getX(), getY() + 2, 0, 0, 32, 32, 32, 32);
        g.drawString(font, getMessage(), getX() + 35, getY() + 3, 0xFFFFFF);
        boolean hint = isHovered() && State.stage >= 2;
        String motd = !hint ? "A Minecraft Server"
                : State.stage == 5 ? "why did you close it" : "there is room for one more";
        g.drawString(font, motd,
                getX() + 35, getY() + 14, 0x808080);
        String count = State.stage >= 2 && State.stage < 8 ? "1/20" : "0/20";
        g.drawString(font, count, getX() + width - 18 - font.width(count), getY() + 3, 0xAAAAAA);
        g.blitSprite(ResourceLocation.withDefaultNamespace("server_list/ping_5"),
                getX() + width - 15, getY() + 3, 10, 8);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (State.banSecondsLeft() > 0) mc.setScreen(new BanScreen());
        else mc.setScreen(new JoiningScreen());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
