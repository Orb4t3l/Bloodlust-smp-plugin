package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CustomArrowDisplay {

    public static void attach(BloodLust plugin, AbstractArrow arrow, ItemStack projectileItem) {
        ItemDisplay display = arrow.getWorld().spawn(arrow.getLocation(), ItemDisplay.class, entity -> {
            entity.setItemStack(projectileItem);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            entity.setPersistent(false);
        });

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!arrow.isValid() || arrow.isDead()) {
                    display.remove();
                    cancel();
                    return;
                }

                Location loc = arrow.getLocation();
                display.teleport(loc);

                Vector vel = arrow.getVelocity();
                if (vel.lengthSquared() > 0.0001) {
                    Vector dir = vel.clone().normalize();
                    Vector3f forward = new Vector3f((float) dir.getX(), (float) dir.getY(), (float) dir.getZ());

                    // Build a rotation that points the flat quad's face along the velocity vector
                    Vector3f up = new Vector3f(0, 1, 0);
                    if (Math.abs(forward.dot(up)) > 0.99f) {
                        up = new Vector3f(1, 0, 0);
                    }
                    Vector3f right = new Vector3f();
                    forward.cross(up, right).normalize();
                    Vector3f trueUp = new Vector3f();
                    right.cross(forward, trueUp).normalize();

                    org.joml.Matrix3f rotMatrix = new org.joml.Matrix3f(
                            right.x, right.y, right.z,
                            trueUp.x, trueUp.y, trueUp.z,
                            -forward.x, -forward.y, -forward.z
                    );
                    Quaternionf quat = new Quaternionf().setFromNormalized(rotMatrix);

                    Transformation transform = display.getTransformation();
                    transform.getLeftRotation().set(quat);
                    transform.getScale().set(new Vector3f(2.0f, 2.0f, 2.0f));
                    display.setTransformation(transform);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}