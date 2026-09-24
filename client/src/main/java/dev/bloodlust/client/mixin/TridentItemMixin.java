package dev.bloodlust.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bloodlust.client.BloodLustClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public class TridentItemMixin {

    // Patches BOTH the "use()" gate (allows starting the charge) and the
    // "onStoppedUsing()" gate (allows the riptide to actually fire on release)
    @WrapOperation(
            method = {
                    "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;)Lnet/minecraft/util/ActionResult;",
                    "onStoppedUsing(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;I)Z"
            },
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerEntity;isTouchingWaterOrRain()Z")
    )
    private boolean bloodlust_allowScepterInLava(PlayerEntity player, Operation<Boolean> original) {
        if (player.isInLava()) {
            ItemStack main = player.getMainHandStack();
            ItemStack off = player.getOffHandStack();
            if (BloodLustClient.isScepterOfHades(main) || BloodLustClient.isScepterOfHades(off)) {
                return true;
            }
        }
        return original.call(player);
    }
}