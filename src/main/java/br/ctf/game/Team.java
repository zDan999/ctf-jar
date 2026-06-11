package br.ctf.game;

import org.bukkit.ChatColor;
import org.bukkit.Color;

public enum Team {
    AZUL("Azul", "§9", Color.fromRGB(0, 0, 255), ChatColor.BLUE),
    VERMELHO("Vermelho", "§c", Color.fromRGB(255, 0, 0), ChatColor.RED);

    private final String displayName;
    private final String chatColor;
    private final Color leatherColor;
    private final ChatColor bukkitColor;

    Team(String displayName, String chatColor, Color leatherColor, ChatColor bukkitColor) {
        this.displayName = displayName;
        this.chatColor = chatColor;
        this.leatherColor = leatherColor;
        this.bukkitColor = bukkitColor;
    }

    public String getDisplayName() { return displayName; }
    public String getChatColor() { return chatColor; }
    public Color getLeatherColor() { return leatherColor; }
    public ChatColor getBukkitColor() { return bukkitColor; }

    public Team getOpponent() {
        return this == AZUL ? VERMELHO : AZUL;
    }
}
