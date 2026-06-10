package dev.bloodlust.client.mixin;

import dev.bloodlust.client.BloodLustClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin to make bloodlust items render at full brightness (fullbright) during blood moon.
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Unique
    private static final ThreadLocal<Boolean> bloodlust_shouldFullbright = ThreadLocal.withInitial(() -> false);

    @Inject(
            method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
            at = @At("HEAD")
    )
    private void bloodlust_checkItem(LivingEntity entity, ItemStack stack, ItemDisplayContext displayContext,
                                     MatrixStack matrices, OrderedRenderCommandQueue renderQueue, int light,
                                     CallbackInfo ci) {
        // Track the current item being rendered for first-person hands
        BloodLustClient.setCurrentRenderingItem(stack);
        boolean shouldGlow = BloodLustClient.isBloodMoonActive() && BloodLustClient.isBloodlustItem(stack);
        bloodlust_shouldFullbright.set(shouldGlow);
    }

    @ModifyArg(
            method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V"),
            index = 2
    )
    private int bloodlust_modifyLight(int light) {
        if (bloodlust_shouldFullbright.get()) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }
        return light;
    }

    @Inject(
            method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
            at = @At("RETURN")
    )
    private void bloodlust_resetFlag(LivingEntity entity, ItemStack stack, ItemDisplayContext displayContext,
                                     MatrixStack matrices, OrderedRenderCommandQueue renderQueue, int light,
                                     CallbackInfo ci) {
        bloodlust_shouldFullbright.set(false);
        BloodLustClient.setCurrentRenderingItem(ItemStack.EMPTY);
    }
}
