package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class CustomArrowDisplay {


    public static void attach(BloodLust plugin, AbstractArrow arrow, ItemStack projectileItem) {
        ItemDisplay display = arrow.getWorld().spawn(arrow.getLocation(), ItemDisplay.class, entity -> {
            entity.setItemStack(projectileItem);
            entity.setBillboard(Display.Billboard.VERTICAL);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);

            Transformation transform = entity.getTransformation();
            transform.getLeftRotation().set(new AxisAngle4f((float) Math.toRadians(90), 1, 0, 0));
            transform.getScale().set(new Vector3f(2.5f, 2.5f, 2.5f));
            entity.setTransformation(transform);

            entity.setPersistent(false);
        });

        arrow.addPassenger(display);
    }
}