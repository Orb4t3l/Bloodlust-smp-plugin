package dev.bloodlust.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bloodlust.client.BloodLustClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public class TridentItemMixin {

    @WrapOperation(
            method = "use",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerEntity;isTouchingWaterOrRain()Z")
    )
    private boolean bloodlust_allowScepterInLava(PlayerEntity player, Operation<Boolean> original,
                                                 net.minecraft.world.World world,
                                                 PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (BloodLustClient.isScepterOfHades(stack) && player.isInLava()) {
            return true;
        }
        return original.call(player);
    }
}