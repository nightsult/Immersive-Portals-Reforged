package net.night.ipreforged.mixin.client;

import net.minecraft.client.sounds.SoundManager;
import net.night.ipreforged.client.LevelScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.2 {
/*import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

@Mixin(SoundManager.class)
public abstract class RemoteSoundsMixin {

    //? if >=1.21.2 {
    /*@Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void ipreforged$skipRemote(CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (LevelScope.remote()) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
    *///?} else {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void ipreforged$skipRemote(CallbackInfo ci) {
        if (LevelScope.remote()) {
            ci.cancel();
        }
    }
    //?}

    @Inject(method = {"playDelayed", "queueTickingSound"}, at = @At("HEAD"), cancellable = true)
    private void ipreforged$skipRemoteLater(CallbackInfo ci) {
        if (LevelScope.remote()) {
            ci.cancel();
        }
    }
}
