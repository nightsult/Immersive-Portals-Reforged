package net.night.ipreforged.bridge;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.night.ipreforged.mixin.client.GameRendererCameraAccess;
//? if >=26.3 {
/*import net.night.ipreforged.mixin.client.GameRendererTargetAccess;
*///?} else {
import net.night.ipreforged.mixin.client.MinecraftAccessor;
//?}

public final class ClientAccess {

    private ClientAccess() {
    }

    public static Screen screen(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.screen();
        *///?} else {
        return mc.screen;
        //?}
    }

    public static boolean overlayShown(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.overlay() != null;
        *///?} else {
        return mc.getOverlay() != null;
        //?}
    }

    public static RenderTarget mainTarget(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gameRenderer.mainRenderTarget();
        *///?} else {
        return mc.getMainRenderTarget();
        //?}
    }

    public static void setMainTarget(Minecraft mc, RenderTarget target) {
        //? if >=26.3 {
        /*((GameRendererTargetAccess) mc.gameRenderer).ipreforged$setMainRenderTarget(target);
        *///?} else {
        ((MinecraftAccessor) mc).ipreforged$setMainRenderTarget(target);
        //?}
    }

    public static Camera mainCamera(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gameRenderer.mainCamera();
        *///?} else {
        return mc.gameRenderer.getMainCamera();
        //?}
    }

    public static void setMainCamera(Minecraft mc, Camera camera) {
        ((GameRendererCameraAccess) mc.gameRenderer).ipreforged$setMainCamera(camera);
    }

    public static boolean hudHidden(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.hud.isHidden();
        *///?} else {
        return mc.options.hideGui;
        //?}
    }

    public static void setHudHidden(Minecraft mc, boolean hidden) {
        //? if >=26.3 {
        /*if (mc.gui.hud.isHidden() != hidden) {
            mc.gui.hud.toggle();
        }
        *///?} else {
        mc.options.hideGui = hidden;
        //?}
    }
}
