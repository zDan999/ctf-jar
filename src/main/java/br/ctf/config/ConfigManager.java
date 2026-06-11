package br.ctf.config;

import br.ctf.CTFPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.List;

public class ConfigManager {
    private final CTFPlugin plugin;
    private FileConfiguration config;
    private File topPlayersFile;
    private FileConfiguration topPlayersConfig;

    public ConfigManager(CTFPlugin plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        this.config = plugin.getConfig();
        this.topPlayersFile = new File(plugin.getDataFolder(), "topjogadores.yml");
        if (!topPlayersFile.exists()) {
            try { topPlayersFile.createNewFile(); } catch (Exception e) { e.printStackTrace(); }
        }
        this.topPlayersConfig = YamlConfiguration.loadConfiguration(topPlayersFile);
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public int getPointsToWin() { return config.getInt("game.points_to_win", 3); }
    public int getGameTimeMinutes() { return config.getInt("game.game_time_minutes", 15); }
    public int getTeamSize() { return config.getInt("game.team_size", 5); }
    public int getRespawnDelay() { return config.getInt("game.respawn_delay_seconds", 5); }
    public int getSpawnProtection() { return config.getInt("game.spawn_protection_seconds", 3); }

    public String getTeamName(String key) { return config.getString("teams." + key + ".name", key); }
    public String getTeamColor(String key) { return config.getString("teams." + key + ".color", "WHITE"); }
    public String getTeamChatColor(String key) { return config.getString("teams." + key + ".chat_color", "§f"); }

    public List<String> getKitItems(String kitName) { return config.getStringList("kits." + kitName + ".items"); }
    public String getKitName(String kitName) { return config.getString("kits." + kitName + ".name", kitName); }
    public String getKitDescription(String kitName) { return config.getString("kits." + kitName + ".description", ""); }
    public String getKitIcon(String kitName) { return config.getString("kits." + kitName + ".icon", "STONE"); }

    public int getTopScore(String playerName) { return topPlayersConfig.getInt(playerName, 0); }
    public void setTopScore(String playerName, int score) {
        topPlayersConfig.set(playerName, score);
        saveTopPlayers();
    }
    public void addTopScore(String playerName, int amount) {
        setTopScore(playerName, getTopScore(playerName) + amount);
    }
    public FileConfiguration getTopPlayersConfig() { return topPlayersConfig; }

    public void saveTopPlayers() {
        try { topPlayersConfig.save(topPlayersFile); } catch (Exception e) { e.printStackTrace(); }
    }
}
