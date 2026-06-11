package br.ctf.listener;

import br.ctf.CTFPlugin;
import br.ctf.game.GameManager;
import br.ctf.game.Team;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerListener implements Listener {
    private final CTFPlugin plugin;

    public PlayerListener(CTFPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player)) {
            event.getDrops().clear();
            event.setKeepInventory(true);
            gm.onPlayerDeath(player);
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player)) {
            Team team = gm.getPlayerTeam(player);
            if (team != null && gm.getArena() != null) {
                event.setRespawnLocation(gm.getArena().getBase(team));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player)) {
            gm.leaveTeam(player);
        }
    }

    @EventHandler
    public void onFriendlyFire(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player damager)) return;
        if (!(event.getEntity() instanceof Player target)) return;

        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(damager) || !gm.isInGame(target)) return;

        Team damagerTeam = gm.getPlayerTeam(damager);
        Team targetTeam = gm.getPlayerTeam(target);

        if (damagerTeam == targetTeam) {
            event.setCancelled(true);
            damager.sendMessage("§cVocê não pode atacar seu próprio time!");
            return;
        }

        if (gm.hasSpawnProtection(target)) {
            event.setCancelled(true);
            damager.sendMessage("§cEste jogador está com proteção de spawn!");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (gm.isInGame(player)) {
            player.sendMessage("§eVocê está no evento! Use /ctf sair para sair.");
        }
    }
}
