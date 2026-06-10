package dev.bloodlust.commands;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class RecipeViewerListener implements Listener {

    private final BloodLust plugin;

    public RecipeViewerListener(BloodLust plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        if (title.startsWith(RecipeViewer.RECIPE_GUI_TITLE_PREFIX)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        if (title.startsWith(RecipeViewer.RECIPE_GUI_TITLE_PREFIX)) {
            event.setCancelled(true);
        }
    }
}
