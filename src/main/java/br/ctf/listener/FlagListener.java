package br.ctf.listener;

import br.ctf.CTFPlugin;
import br.ctf.game.Flag;
import br.ctf.game.GameManager;
import br.ctf.game.Team;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Banner;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

public class FlagListener implements Listener {
    private final CTFPlugin plugin;

    public FlagListener(CTFPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onFlagBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(player)) return;

        Material type = event.getBlock().getType();
        if (type != Material.BLUE_BANNER && type != Material.RED_BANNER
                && type != Material.BLUE_WALL_BANNER && type != Material.RED_WALL_BANNER) return;

        Team flagTeam = (type == Material.BLUE_BANNER || type == Material.BLUE_WALL_BANNER)
                ? Team.AZUL : Team.VERMELHO;

        Flag flag = gm.getFlag(flagTeam);
        if (flag == null) return;

        if (!flag.isAtBase()) return;

        Team playerTeam = gm.getPlayerTeam(player);
        if (playerTeam != null && gm.hasTeamCarryingFlag(playerTeam)) {
            player.sendMessage("§cSeu time já está com a bandeira " + flagTeam.getChatColor()
                    + flagTeam.getDisplayName() + "§c!");
            event.setCancelled(true);
            return;
        }

        if (playerTeam == flagTeam) {
            player.sendMessage("§cVocê não pode pegar a bandeira do seu próprio time!");
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);
        event.getBlock().setType(Material.AIR);
        flag.setCarrier(player);

        ItemStack bannerItem = new ItemStack(
                flagTeam == Team.AZUL ? Material.BLUE_BANNER : Material.RED_BANNER);
        player.getInventory().addItem(bannerItem);
        player.updateInventory();

        gm.broadcast("§e" + flagTeam.getChatColor() + flagTeam.getDisplayName()
                + " §e>> §f" + player.getName() + " §epegou a bandeira!");
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1f);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(player)) return;

        Material type = event.getBlock().getType();
        if (type == Material.BLUE_BANNER || type == Material.RED_BANNER) {
            event.setCancelled(true);
        }
    }
}
