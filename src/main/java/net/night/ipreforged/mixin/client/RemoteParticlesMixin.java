package net.night.ipreforged.mixin.client;

import net.minecraft.client.particle.ParticleEngine;
import net.night.ipreforged.client.LevelScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class RemoteParticlesMixin {

    @Inject(method = {"add", "createTrackingEmitter"}, at = @At("HEAD"), cancellable = true)
    private void ipreforged$skipRemote(CallbackInfo ci) {
        if (LevelScope.remote()) {
            ci.cancel();
        }
    }
}
