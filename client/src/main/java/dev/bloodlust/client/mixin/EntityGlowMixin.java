package dev.bloodlust.client.mixin;

import dev.bloodlust.client.BloodLustClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityGlowMixin {

    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void bloodlust$overrideGlowColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;

        // Only apply to players
        if (self instanceof PlayerEntity player) {
            // Check if this player should have red glow
            if (BloodLustClient.shouldPlayerHaveRedGlow(player.getUuid())) {
                // Return red color (0xRRGGBB format)
                cir.setReturnValue(0xFF0000);
            }
        }
    }
}
