package net.night.ipreforged.mixin.client;

import net.minecraft.client.Minecraft;
import net.night.ipreforged.client.ClientPortalCrossing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class TickCrossingMixin {

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void ipreforged$crossBeforeTick(CallbackInfo ci) {
        ClientPortalCrossing.beforeTick();
    }
}
