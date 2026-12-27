package dev.blank.mixin;

import com.mojang.authlib.GameProfile;
import dev.blank.Director;
import dev.blank.Blank;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the nameless player a blob for a head in the tab list. */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Shadow @Final private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void blank$blob(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!Director.GHOST.equals(profile.getId())) return;
        cir.setReturnValue(new PlayerSkin(
                ResourceLocation.fromNamespaceAndPath(Blank.ID, "textures/entity/blob" + (net.minecraft.Util.getMillis() / 200 % 4) + ".png"),
                null, null, null, PlayerSkin.Model.WIDE, true));
    }
}
