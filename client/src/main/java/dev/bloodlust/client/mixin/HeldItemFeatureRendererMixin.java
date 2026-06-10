package dev.bloodlust.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bloodlust.client.BloodLustClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin to make bloodlust items render at full brightness in third person view.
 * Uses WrapOperation to track the specific item being rendered for each hand.
 */
@Mixin(HeldItemFeatureRenderer.class)
public class HeldItemFeatureRendererMixin {

    @WrapOperation(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/ArmedEntityRenderState;FF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/entity/feature/HeldItemFeatureRenderer;renderItem(Lnet/minecraft/client/render/entity/state/ArmedEntityRenderState;Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"
            )
    )
    private void bloodlust_wrapRenderItem(HeldItemFeatureRenderer instance,
                                          ArmedEntityRenderState state, ItemRenderState itemRenderState,
                                          ItemStack stack, Arm arm, MatrixStack matrices,
                                          OrderedRenderCommandQueue renderQueue, int light,
                                          Operation<Void> original) {
        // Set the current rendering item if it's a bloodlust item
        if (BloodLustClient.isBloodMoonActive() && BloodLustClient.isBloodlustItem(stack)) {
            BloodLustClient.setCurrentRenderingItem(stack);
        }

        // Call the original renderItem
        original.call(instance, state, itemRenderState, stack, arm, matrices, renderQueue, light);

        // Reset the tracking after this specific item is done
        BloodLustClient.setCurrentRenderingItem(ItemStack.EMPTY);
    }
}
