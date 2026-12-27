package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.bridge.Convert;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.SkyRenderer;
*///?} else {
import net.minecraft.client.renderer.LevelRenderer;
//?}

/** The sky is black below the horizon for a player under sea level: in a view it goes by where the view looks from. */
//? if >=1.21.2 {
/*@Mixin(SkyRenderer.class)
*///?} else {
@Mixin(LevelRenderer.class)
//?}
public abstract class SkyHorizonMixin {

    //? if >=1.21.2 {
    /*@ModifyExpressionValue(method = "shouldRenderDarkDisc", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
    *///?} else {
    @ModifyExpressionValue(method = "renderSky", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
    //?}
    private Vec3 ipreforged$eyeOfTheView(Vec3 player) {
        return RenderViews.isRenderingPortalView() ? Convert.vec(RenderViews.current().eye()) : player;
    }
}
