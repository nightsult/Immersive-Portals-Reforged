package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.culling.Frustum;
import net.night.ipreforged.api.client.RenderViews;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Frustum.class)
public abstract class FrustumMixin {

    @WrapMethod(method = "offsetToFullyIncludeCameraCube")
    private Frustum ipreforged$noOffsetInPortalViews(int offset, Operation<Frustum> original) {
        if (RenderViews.isRenderingPortalView()) {
            return (Frustum) (Object) this;
        }
        return original.call(offset);
    }
}
