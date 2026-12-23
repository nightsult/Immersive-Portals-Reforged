package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.night.ipreforged.client.FacadeStore;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Pseudo
@Mixin(targets = "com.portingdeadmods.cable_facades.utils.ClientFacadeManager", remap = false)
public abstract class FacadeManagerMixin {

    @ModifyExpressionValue(method = "*", remap = false, require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, remap = false,
        target = "Lcom/portingdeadmods/cable_facades/utils/ClientFacadeManager;FACADED_BLOCKS:Ljava/util/Map;"))
    private static Map<?, ?> ipreforged$blocksOfThisLevel(Map<?, ?> original) {
        return FacadeStore.blocks();
    }

    @ModifyExpressionValue(method = "*", remap = false, require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, remap = false,
        target = "Lcom/portingdeadmods/cable_facades/utils/ClientFacadeManager;LOADED_BLOCKS:Ljava/util/Map;"))
    private static Map<?, ?> ipreforged$chunksOfThisLevel(Map<?, ?> original) {
        return FacadeStore.chunks();
    }

    @Inject(method = "clear", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void ipreforged$clearEveryLevel(CallbackInfo ci) {
        FacadeStore.clear();
        ci.cancel();
    }
}
