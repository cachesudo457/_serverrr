package dev.blank.mixin;

import dev.blank.client.OldLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paints over the loading screen so the swap looks like blacking out. Loading still runs underneath. */
@Mixin(LoadingOverlay.class)
public abstract class BlackoutMixin {
    @Inject(method = "render", at = @At("RETURN"))
    private void blank$black(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (OldLook.blackedOut()) OldLook.draw(g);
    }
}
