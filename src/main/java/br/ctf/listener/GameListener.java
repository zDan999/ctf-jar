package br.ctf.listener;

import br.ctf.CTFPlugin;
import br.ctf.game.GameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;

public class GameListener implements Listener {
    private final CTFPlugin plugin;

    public GameListener(CTFPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player) && gm.getState() == br.ctf.game.GameState.PLAYING) {
            event.setCancelled(true);
            player.sendMessage("§cVocê não pode jogar itens no chão durante o evento!");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getView().getTitle().equals("§8Selecione seu Kit")) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(player)) return;

        Inventory top = event.getView().getTopInventory();
        if (top != null && top.getType() != InventoryType.PLAYER && top.getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTitle().equals("§8Selecione seu Kit")) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(player)) return;

        Inventory top = event.getView().getTopInventory();
        if (top != null && top.getType() != InventoryType.PLAYER && top.getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player) && event.getRightClicked() instanceof Player) {
            event.setCancelled(true);
            player.sendMessage("§cVocê não pode passar itens para outros jogadores!");
        }
    }
}
