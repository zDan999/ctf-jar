package br.ctf.game;

import br.ctf.CTFPlugin;
import br.ctf.config.ConfigManager;
import br.ctf.kit.KitManager;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scoreboard.*;
import org.bukkit.util.BoundingBox;

import java.io.File;
import java.time.Duration;
import java.util.*;

public class GameManager {
    private final CTFPlugin plugin;
    private GameState state = GameState.WAITING;
    private Arena arena;
    private int taskId = -1;
    private int gameTimeLeft;
    private int[] score = new int[2];
    private final Map<UUID, Team> playerTeams = new HashMap<>();
    private final Map<Team, Flag> flags = new HashMap<>();
	private final Map<UUID, Long> spawnProtection = new HashMap<>();
    private final Map<UUID, BossBar> playerBossBars = new HashMap<>();
    private final Map<UUID, SavedInventory> playerInventories = new HashMap<>();

    private static final String ARENAS_FILE = "arena.yml";

    public GameManager(CTFPlugin plugin) {
        this.plugin = plugin;
        loadArena();
    }

    public GameState getState() { return state; }

    public Arena getArena() { return arena; }

    public void setArena(Arena arena) {
        this.arena = arena;
        saveArena();
    }

    public void resetArena() {
        this.arena = null;
        File file = new File(plugin.getDataFolder(), ARENAS_FILE);
        if (file.exists()) file.delete();
    }

    private void loadArena() {
        File file = new File(plugin.getDataFolder(), ARENAS_FILE);
        if (!file.exists()) return;
        org.bukkit.configuration.file.YamlConfiguration config = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
        String worldName = config.getString("world");
        if (worldName == null) return;
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;
        Arena a = new Arena(world);
        a.loadFromConfig(config);
        this.arena = a;
    }

    public void saveArena() {
        if (arena == null) return;
        org.bukkit.configuration.file.YamlConfiguration config = new org.bukkit.configuration.file.YamlConfiguration();
        arena.saveToConfig(config);
        try {
            config.save(new File(plugin.getDataFolder(), ARENAS_FILE));
        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao salvar arena: " + e.getMessage());
        }
    }

    public Team getPlayerTeam(Player player) { return playerTeams.get(player.getUniqueId()); }
    public Map<UUID, Team> getPlayerTeams() { return playerTeams; }
    public boolean isInGame(Player player) { return playerTeams.containsKey(player.getUniqueId()); }

    public Flag getFlag(Team team) { return flags.get(team); }

    public boolean hasTeamCarryingFlag(Team team) {
        Flag flag = flags.get(team.getOpponent());
        return flag != null && flag.hasCarrier() && flag.getCarrier() != null;
    }

    public boolean joinTeam(Player player) {
        if (playerTeams.size() >= getMaxPlayers()) {
            player.sendMessage("§cO evento já está lotado!");
            return false;
        }
        if (playerTeams.containsKey(player.getUniqueId())) {
            player.sendMessage("§cVocê já está no evento!");
            return false;
        }
        if (state != GameState.WAITING && state != GameState.STARTING) {
            player.sendMessage("§cA partida já está em andamento!");
            return false;
        }
        saveInventory(player);
        player.getInventory().clear();
        Team team = getLeastPopulatedTeam();
        playerTeams.put(player.getUniqueId(), team);
        if (arena != null && arena.getLobby() != null) {
            player.teleport(arena.getLobby());
        } else if (arena != null && arena.getSpawn(team) != null) {
            player.teleport(arena.getSpawn(team));
        } else if (arena != null && arena.getBase(team) != null) {
            player.teleport(arena.getBase(team));
        }
        player.sendMessage("§aVocê entrou no time " + team.getChatColor() + team.getDisplayName());
        updateScoreboard();
        return true;
    }

    public void leaveTeam(Player player) {
        if (!playerTeams.containsKey(player.getUniqueId())) {
            player.sendMessage("§cVocê não está no evento!");
            return;
        }
        playerTeams.remove(player.getUniqueId());
        clearPlayerEffects(player);
        player.getInventory().clear();
        player.updateInventory();
        restoreInventory(player);
        player.teleport(Objects.requireNonNull(Bukkit.getWorlds().get(0).getSpawnLocation()));
        player.sendMessage("§eVocê saiu do evento.");
        updateScoreboard();
    }

    public void startGame() {
        if (arena == null) { broadcast("§cA arena não foi definida!"); return; }
        if (playerTeams.size() < 2) { broadcast("§cPrecisa de pelo menos 2 jogadores!"); return; }

        state = GameState.PLAYING;
        gameTimeLeft = plugin.getConfigManager().getGameTimeMinutes() * 60;
        score[0] = 0;
        score[1] = 0;

        flags.put(Team.AZUL, new Flag(Team.AZUL, arena.getBaseAzul()));
        flags.put(Team.VERMELHO, new Flag(Team.VERMELHO, arena.getBaseVermelho()));

        for (Map.Entry<UUID, Team> entry : playerTeams.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null) {
                spawnPlayer(p, entry.getValue());
            }
        }

        plugin.getKitManager().getAllKits().forEach(kit -> {});
        playerTeams.forEach((uuid, team) -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                plugin.getKitManager().setKitLocked(p, true);
                plugin.getKitManager().applyKitToPlayer(p);
            }
        });

        spawnFlags();
        updateScoreboard();
        broadcast("§a§lPARTIDA INICIADA!");
        broadcast("§eCapture a bandeira inimiga e leve até sua base!");
        broadcast("§ePrimeiro time a §6" + plugin.getConfigManager().getPointsToWin() + " §epontos vence!");

        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::tick, 0L, 20L);
    }

    public void stopGame() {
        if (state == GameState.WAITING) return;
        state = GameState.WAITING;
        if (taskId != -1) { Bukkit.getScheduler().cancelTask(taskId); taskId = -1; }

        for (Flag flag : flags.values()) flag.reset();

        for (UUID uuid : playerTeams.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                clearPlayerEffects(p);
                p.getInventory().clear();
                p.updateInventory();
                restoreInventory(p);
                plugin.getKitManager().setKitLocked(p, false);
                if (arena != null && arena.getLobby() != null) {
                    p.teleport(arena.getLobby());
                } else {
                    p.teleport(Objects.requireNonNull(Bukkit.getWorlds().get(0).getSpawnLocation()));
                }
            }
        }
        playerTeams.clear();
        flags.clear();
        removeAllScoreboards();
        removeBossBars();
        broadcast("§c§lPARTIDA ENCERRADA!");
    }

    public void scorePoint(Player scorer) {
        Team scorerTeam = playerTeams.get(scorer.getUniqueId());
        if (scorerTeam == null) return;

        Flag carriedFlag = flags.get(scorerTeam.getOpponent());
        if (carriedFlag == null || !carriedFlag.hasCarrier() || !carriedFlag.getCarrier().equals(scorer)) return;

        int idx = scorerTeam.ordinal();
        score[idx]++;

        plugin.getConfigManager().addTopScore(scorer.getName(), 1);

        carriedFlag.reset();
        spawnFlagAtBase(scorerTeam.getOpponent());
        removeBannerFromInventory(scorer, scorerTeam.getOpponent());

        updateScoreboard();
        broadcast(scorerTeam.getChatColor() + scorer.getName() + " §fmarcou um ponto para o time "
                + scorerTeam.getChatColor() + scorerTeam.getDisplayName());
        broadcast("§6" + score[0] + " §f- §6" + score[1]);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1f, 1f);
        }

        if (score[idx] >= plugin.getConfigManager().getPointsToWin()) {
            endGame(scorerTeam);
        }
    }

    private void endGame(Team winner) {
        state = GameState.ENDING;
        broadcast("§6§l========================================");
        broadcast("§a§lVITÓRIA DO TIME " + winner.getChatColor() + winner.getDisplayName().toUpperCase() + " §a§l!");
        broadcast("§6§l========================================");

        if (taskId != -1) { Bukkit.getScheduler().cancelTask(taskId); taskId = -1; }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (UUID uuid : playerTeams.keySet()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    plugin.getKitManager().setKitLocked(p, false);
                }
            }
            stopGame();
        }, 200L);
    }

    public void onPlayerDeath(Player player) {
        Flag flag = getCarriedFlag(player);
        if (flag != null) {
            flag.reset();
            spawnFlagAtBase(flag.getOwner());
            broadcast("§cA bandeira " + flag.getOwner().getChatColor()
                    + flag.getOwner().getDisplayName() + " §cvoltou para a base!");
        }
        Team team = playerTeams.get(player.getUniqueId());
        if (team != null) {
            int delay = plugin.getConfigManager().getRespawnDelay();
            player.sendMessage("§7Você morreu! Aguarde " + delay + " segundos para renascer...");
            player.setGameMode(GameMode.SPECTATOR);
            Bukkit.getScheduler().runTaskLater(plugin, () -> respawnPlayer(player, team), delay * 20L);
        }
    }

    private void respawnPlayer(Player player, Team team) {
        player.spigot().respawn();
        player.setGameMode(GameMode.SURVIVAL);
        Location spawn = arena.getSpawn(team);
        player.teleport(spawn != null ? spawn : arena.getBase(team));
        player.setHealth(20);
        player.setFoodLevel(20);
        plugin.getKitManager().applyKitToPlayer(player);
        spawnProtection.put(player.getUniqueId(), System.currentTimeMillis()
                + plugin.getConfigManager().getSpawnProtection() * 1000L);
        player.sendMessage("§aVocê renasceu!");
    }

    private Flag getCarriedFlag(Player player) {
        for (Flag flag : flags.values()) {
            if (flag.hasCarrier() && flag.getCarrier().equals(player)) return flag;
        }
        return null;
    }

    private void spawnFlags() {
        spawnFlagAtBase(Team.AZUL);
        spawnFlagAtBase(Team.VERMELHO);
    }

    private void spawnFlagAtBase(Team team) {
        Flag flag = flags.get(team);
        if (flag == null) return;
        Location loc = flag.getSpawnLocation();
        if (loc == null) return;
        loc.getBlock().setType(Material.valueOf(team == Team.AZUL ? "BLUE_BANNER" : "RED_BANNER"));
    }

    private void removeBannerFromInventory(Player player, Team team) {
        Material banner = team == Team.AZUL ? Material.BLUE_BANNER : Material.RED_BANNER;
        player.getInventory().remove(banner);
        player.updateInventory();
    }

    private void spawnPlayer(Player player, Team team) {
        Location spawn = arena.getSpawn(team);
        player.teleport(spawn != null ? spawn : arena.getBase(team));
        player.setHealth(20);
        player.setFoodLevel(20);
        player.setGameMode(GameMode.SURVIVAL);
        applyTeamArmor(player, team);
        spawnProtection.put(player.getUniqueId(), System.currentTimeMillis()
                + plugin.getConfigManager().getSpawnProtection() * 1000L);
    }

    public void applyTeamArmor(Player player, Team team) {
        ItemStack helmet = new ItemStack(Material.LEATHER_HELMET);
        LeatherArmorMeta meta = (LeatherArmorMeta) helmet.getItemMeta();
        meta.setColor(team.getLeatherColor());
        meta.setUnbreakable(true);
        helmet.setItemMeta(meta);
        player.getInventory().setHelmet(helmet);
    }

    private void clearPlayerEffects(Player player) {
        player.setGlowing(false);
        player.playerListName(Component.text(player.getName()));
        player.setScoreboard(Objects.requireNonNull(Bukkit.getScoreboardManager()).getNewScoreboard());
        BossBar bar = playerBossBars.remove(player.getUniqueId());
        if (bar != null) player.hideBossBar(bar);
    }

    private Team getLeastPopulatedTeam() {
        int azulCount = 0, vermelhoCount = 0;
        for (Team t : playerTeams.values()) {
            if (t == Team.AZUL) azulCount++;
            else vermelhoCount++;
        }
        if (azulCount < vermelhoCount) return Team.AZUL;
        if (vermelhoCount < azulCount) return Team.VERMELHO;
        return Math.random() < 0.5 ? Team.AZUL : Team.VERMELHO;
    }

    private int getMaxPlayers() {
        return plugin.getConfigManager().getTeamSize() * 2;
    }

    private void saveInventory(Player player) {
        playerInventories.put(player.getUniqueId(), new SavedInventory(player));
    }

    private void restoreInventory(Player player) {
        SavedInventory saved = playerInventories.remove(player.getUniqueId());
        if (saved != null) saved.restore(player);
    }

    private static class SavedInventory {
        private final ItemStack[] contents;
        private final ItemStack[] armor;
        private final ItemStack offHand;

        SavedInventory(Player player) {
            this.contents = player.getInventory().getContents();
            this.armor = player.getInventory().getArmorContents();
            this.offHand = player.getInventory().getItemInOffHand();
        }

        void restore(Player player) {
            player.getInventory().clear();
            player.getInventory().setContents(contents);
            player.getInventory().setArmorContents(armor);
            player.getInventory().setItemInOffHand(offHand);
        }
    }

    private void tick() {
        if (state != GameState.PLAYING) return;
        gameTimeLeft--;
        updateBossBar();
        checkFlagCarrierBeam();
        checkCapture();
        updateScoreboard();
        if (gameTimeLeft <= 0) {
            broadcast("§c§lTEMPO ESGOTADO!");
            Team winner = score[0] > score[1] ? Team.AZUL :
                          score[1] > score[0] ? Team.VERMELHO : null;
            if (winner != null) endGame(winner);
            else { broadcast("§eEmpate!"); stopGame(); }
        }
    }

    private void checkCapture() {
        for (Map.Entry<UUID, Team> entry : playerTeams.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p == null) continue;
            Flag flag = getCarriedFlag(p);
            if (flag != null && arena.isAtOwnBase(p.getLocation(), entry.getValue())) {
                scorePoint(p);
            }
        }
    }

    private void checkFlagCarrierBeam() {
        for (Flag flag : flags.values()) {
            if (flag.hasCarrier() && flag.getCarrier() != null) {
                Location loc = flag.getCarrier().getLocation().add(0, 2, 0);
                World w = loc.getWorld();
                if (w != null) {
                    Color color = flag.getOwner().getLeatherColor();
                    w.spawnParticle(Particle.DUST, loc, 1, 0, 0.5, 0,
                            new Particle.DustOptions(color, 2));
                }
            }
        }
    }

    private void updateBossBar() {
        int minutes = gameTimeLeft / 60;
        int seconds = gameTimeLeft % 60;
        String timeStr = String.format("%02d:%02d", minutes, seconds);
        String flagStatus = "";
        for (Flag flag : flags.values()) {
            if (flag.hasCarrier() && flag.getCarrier() != null) {
                flagStatus += flag.getOwner().getChatColor() + flag.getOwner().getDisplayName()
                        + " §7-> §f" + flag.getCarrier().getName() + " ";
            }
        }
        String title = "§6CTF §7| §9" + score[0] + " §7- §c" + score[1] + " §7| §e" + timeStr;
        if (!flagStatus.isEmpty()) title += " §7| " + flagStatus;

        Component bossBarText = Component.text(title);
        for (UUID uuid : playerTeams.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            BossBar bar = playerBossBars.get(uuid);
            if (bar == null) {
                bar = BossBar.bossBar(bossBarText, 1f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
                playerBossBars.put(uuid, bar);
                p.showBossBar(bar);
            } else {
                bar.name(bossBarText);
            }
        }
    }

    private void removeBossBars() {
        for (Map.Entry<UUID, BossBar> entry : playerBossBars.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null) p.hideBossBar(entry.getValue());
        }
        playerBossBars.clear();
    }

    public void updateScoreboard() {
        int totalPlayers = playerTeams.size();
        int baseScore = 20 + totalPlayers;

        for (Map.Entry<UUID, Team> entry : playerTeams.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p == null) continue;
            Scoreboard board = Objects.requireNonNull(Bukkit.getScoreboardManager()).getNewScoreboard();
            Objective obj = board.registerNewObjective("ctf", "dummy",
                    Component.text("§6§lCTF - ROUBE A BANDEIRA"));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);

            int line = baseScore;

            obj.getScore("§ePlacar: §6" + score[0] + " §7- §c" + score[1]).setScore(line--);
            obj.getScore("§3").setScore(line--);

            obj.getScore("§c🔴 Vermelho").setScore(line--);
            for (Map.Entry<UUID, Team> e : playerTeams.entrySet()) {
                if (e.getValue() == Team.VERMELHO) {
                    Player vp = Bukkit.getPlayer(e.getKey());
                    if (vp != null) obj.getScore(" §f" + vp.getName()).setScore(line--);
                }
            }
            obj.getScore("§2").setScore(line--);

            obj.getScore("§9🔵 Azul").setScore(line--);
            for (Map.Entry<UUID, Team> e : playerTeams.entrySet()) {
                if (e.getValue() == Team.AZUL) {
                    Player ap = Bukkit.getPlayer(e.getKey());
                    if (ap != null) obj.getScore(" §f" + ap.getName()).setScore(line--);
                }
            }
            obj.getScore("§1").setScore(line);

            p.setScoreboard(board);
        }
    }

    private void removeAllScoreboards() {
        for (UUID uuid : playerTeams.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
        }
    }

    public void broadcast(String msg) {
        for (UUID uuid : playerTeams.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.sendMessage(msg);
        }
    }

    public int getScore(Team team) {
        return score[team.ordinal()];
    }

    public String getTopPlayers(int limit) {
        ConfigManager cfg = plugin.getConfigManager();
        Map<String, Integer> scores = new HashMap<>();
        for (String key : cfg.getTopPlayersConfig().getKeys(false)) {
            scores.put(key, cfg.getTopPlayersConfig().getInt(key, 0));
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        StringBuilder sb = new StringBuilder();
        sb.append("§6§l=== TOP PONTUADORES ===\n");
        if (sorted.isEmpty()) {
            sb.append("§7Nenhum ponto marcado ainda.\n");
        } else {
            int rank = 1;
            for (Map.Entry<String, Integer> entry : sorted) {
                if (rank > limit) break;
                sb.append("§e#" + rank + " §f" + entry.getKey() + " §7- §6" + entry.getValue() + " ponto(s)\n");
                rank++;
            }
        }
        return sb.toString();
    }

    public boolean hasSpawnProtection(Player player) {
        Long until = spawnProtection.get(player.getUniqueId());
        return until != null && System.currentTimeMillis() < until;
    }
}
