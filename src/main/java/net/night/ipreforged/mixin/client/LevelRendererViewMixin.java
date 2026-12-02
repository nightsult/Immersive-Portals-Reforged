package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.api.client.ViewInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererViewMixin {

    @WrapOperation(method = "setupRender", require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getX()D"))
    private double ipreforged$viewX(LocalPlayer player, Operation<Double> original) {
        ViewInfo view = RenderViews.current();
        return view != null ? view.eye().x() : original.call(player);
    }

    @WrapOperation(method = "setupRender", require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getY()D"))
    private double ipreforged$viewY(LocalPlayer player, Operation<Double> original) {
        ViewInfo view = RenderViews.current();
        return view != null ? view.eye().y() : original.call(player);
    }

    @WrapOperation(method = "setupRender", require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getZ()D"))
    private double ipreforged$viewZ(LocalPlayer player, Operation<Double> original) {
        ViewInfo view = RenderViews.current();
        return view != null ? view.eye().z() : original.call(player);
    }
}
