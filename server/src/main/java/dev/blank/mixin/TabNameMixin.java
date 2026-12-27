package dev.blank.mixin;

import dev.blank.Director;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A name that keeps rewriting itself in the tab list. */
@Mixin(PlayerTabOverlay.class)
public abstract class TabNameMixin {
    @Inject(method = "getNameForDisplay", at = @At("HEAD"), cancellable = true)
    private void blank$glitch(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        if (!Director.GHOST.equals(info.getProfile().getId())) return;
        String shapes = "\u2588\u2593\u2592\u2591#$%&";
        ChatFormatting[] colours = { ChatFormatting.BLACK, ChatFormatting.WHITE, ChatFormatting.DARK_PURPLE };
        java.util.Random r = new java.util.Random(Util.getMillis() / 200);
        var name = Component.empty();
        int length = 16 + r.nextInt(14);                 // the row stretches and shrinks
        for (int i = 0; i < length; i++)
            name.append(Component.literal(String.valueOf(shapes.charAt(r.nextInt(shapes.length()))))
                    .withStyle(colours[r.nextInt(3)]));
        cir.setReturnValue(name);
    }
}
