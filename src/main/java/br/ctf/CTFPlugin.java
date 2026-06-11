package br.ctf;

import br.ctf.command.CTFCommand;
import br.ctf.config.ConfigManager;
import br.ctf.game.GameManager;
import br.ctf.kit.KitManager;
import br.ctf.listener.FlagListener;
import br.ctf.listener.GameListener;
import br.ctf.listener.PlayerListener;
import org.bukkit.plugin.java.JavaPlugin;

public class CTFPlugin extends JavaPlugin {
    private static CTFPlugin instance;
    private ConfigManager configManager;
    private GameManager gameManager;
    private KitManager kitManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        this.gameManager = new GameManager(this);
        this.kitManager = new KitManager(this);
        this.kitManager.loadKits();

        CTFCommand cmd = new CTFCommand(this);
        getCommand("ctf").setExecutor(cmd);
        getCommand("ctf").setTabCompleter(cmd);

        getServer().getPluginManager().registerEvents(new FlagListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GameListener(this), this);

        getLogger().info("CTF Plugin ativado!");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.stopGame();
        }
        getLogger().info("CTF Plugin desativado!");
    }

    public static CTFPlugin getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public GameManager getGameManager() { return gameManager; }
    public KitManager getKitManager() { return kitManager; }
}
