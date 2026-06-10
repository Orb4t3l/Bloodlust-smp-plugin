package dev.bloodlust.client.mixin;

import dev.bloodlust.client.BloodLustClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "getTooltip", at = @At("RETURN"))
    private void bloodlust_modifyTooltip(Item.TooltipContext context, PlayerEntity player, TooltipType type, CallbackInfoReturnable<List<Text>> cir) {
        List<Text> tooltip = cir.getReturnValue();

        // Get the custom keybind name
        String keybindName = BloodLustClient.getAbilityKeybindName();

        // Iterate and modify tooltip lines
        for (int i = 0; i < tooltip.size(); i++) {
            Text line = tooltip.get(i);
            String lineString = line.getString();

            // Check for Bloodlust Blade keybind
            if (lineString.contains("[Swap Hands]")) {
                String newText = lineString.replace("[Swap Hands]", "[" + keybindName + "]");
                tooltip.set(i, Text.literal(newText).setStyle(line.getStyle()));
            }
            // Check for Cloak of the Dead keybind
            else if (lineString.contains("[Sneak + Drop]")) {
                String newText = lineString.replace("[Sneak + Drop]", "[" + keybindName + "]");
                tooltip.set(i, Text.literal(newText).setStyle(line.getStyle()));
            }
        }
    }

}
