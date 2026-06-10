package dev.bloodlust.client.mixin;

import dev.bloodlust.client.BloodLustClient;
import net.minecraft.client.render.SkyRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SkyRendering.class)
public abstract class SkyColorMixin {

    @ModifyVariable(method = "renderTopSky", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int bloodlust_modifyTopSkyColor(int originalColor) {
        if (BloodLustClient.hasTint()) {
            // Extract RGB components from packed int
            int r = (originalColor >> 16) & 0xFF;
            int g = (originalColor >> 8) & 0xFF;
            int b = originalColor & 0xFF;

            // Apply red tint
            float intensity = BloodLustClient.getRedTintIntensity();
            r = Math.min(255, (int)(r + (255 - r) * intensity));
            g = (int)(g * (1.0f - intensity * 0.6f));
            b = (int)(b * (1.0f - intensity * 0.6f));

            // Pack back into int
            return (r << 16) | (g << 8) | b;
        }
        return originalColor;
    }
}
