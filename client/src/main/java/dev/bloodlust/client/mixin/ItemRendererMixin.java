package dev.bloodlust.client.mixin;

import dev.bloodlust.client.BloodLustClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.item.ItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin to ensure bloodlust items render at full brightness with flat shading.
 */
@Mixin(ItemRenderState.LayerRenderState.class)
public class ItemRendererMixin {

    @ModifyVariable(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    private int bloodlust_modifyLight(int light) {
        if (BloodLustClient.isBloodMoonActive() && BloodLustClient.shouldCurrentItemGlow()) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }
        return light;
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V", at = @At("HEAD"))
    private void bloodlust_disableFaceShading(CallbackInfo ci) {
        if (BloodLustClient.isBloodMoonActive() && BloodLustClient.shouldCurrentItemGlow()) {
            ((ItemRenderState.LayerRenderState) (Object) this).setUseLight(false);
        }
    }
}
