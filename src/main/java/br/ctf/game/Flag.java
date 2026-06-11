package br.ctf.game;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class Flag {
    private final Team owner;
    private Location spawnLocation;
    private Player carrier;
    private boolean atBase;

    public Flag(Team owner, Location spawnLocation) {
        this.owner = owner;
        this.spawnLocation = spawnLocation;
        this.atBase = true;
        this.carrier = null;
    }

    public Team getOwner() { return owner; }
    public Location getSpawnLocation() { return spawnLocation; }
    public void setSpawnLocation(Location loc) { this.spawnLocation = loc; }

    public Player getCarrier() { return carrier; }
    public boolean hasCarrier() { return carrier != null; }

    public void setCarrier(Player player) {
        this.carrier = player;
        this.atBase = (player == null);
    }

    public boolean isAtBase() { return atBase; }

    public void reset() {
        this.carrier = null;
        this.atBase = true;
    }
}
