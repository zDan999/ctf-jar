package br.ctf.game;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.BoundingBox;

public class Arena {
    private final String name;
    private final World world;
    private BoundingBox bounds;
    private Location baseAzul;
    private Location baseVermelho;
    private Location spawnAzul;
    private Location spawnVermelho;
    private Location lobby;
    private Location pos1;
    private Location pos2;

    public Arena(String name, World world) {
        this.name = name;
        this.world = world;
    }

    public Arena(World world) {
        this("default", world);
    }

    public Arena(World world, BoundingBox bounds) {
        this("default", world);
        this.bounds = bounds;
    }

    public String getName() { return name; }
    public World getWorld() { return world; }
    public BoundingBox getBounds() { return bounds; }
    public void setBounds(BoundingBox bounds) { this.bounds = bounds; }

    public Location getBaseAzul() { return baseAzul; }
    public void setBaseAzul(Location loc) { this.baseAzul = loc; }

    public Location getBaseVermelho() { return baseVermelho; }
    public void setBaseVermelho(Location loc) { this.baseVermelho = loc; }

    public Location getBase(Team team) {
        return team == Team.AZUL ? baseAzul : baseVermelho;
    }

    public void setBase(Team team, Location loc) {
        if (team == Team.AZUL) baseAzul = loc.clone();
        else baseVermelho = loc.clone();
    }

    public Location getSpawn(Team team) {
        return team == Team.AZUL ? spawnAzul : spawnVermelho;
    }

    public void setSpawn(Team team, Location loc) {
        if (team == Team.AZUL) spawnAzul = loc.clone();
        else spawnVermelho = loc.clone();
    }

    public Location getLobby() { return lobby; }
    public void setLobby(Location loc) { this.lobby = loc; }

    public Location getPos1() { return pos1; }
    public void setPos1(Location loc) { this.pos1 = loc; }

    public Location getPos2() { return pos2; }
    public void setPos2(Location loc) { this.pos2 = loc; }

    public boolean hasBothPositions() { return pos1 != null && pos2 != null; }

    public void buildBoundsFromPositions() {
        if (!hasBothPositions()) return;
        double x1 = Math.min(pos1.getX(), pos2.getX());
        double y1 = Math.min(pos1.getY(), pos2.getY());
        double z1 = Math.min(pos1.getZ(), pos2.getZ());
        double x2 = Math.max(pos1.getX(), pos2.getX());
        double y2 = Math.max(pos1.getY(), pos2.getY());
        double z2 = Math.max(pos1.getZ(), pos2.getZ());
        this.bounds = new BoundingBox(x1, y1, z1, x2, y2, z2);
    }

    public boolean isInside(Location loc) {
        if (bounds == null) return false;
        if (!loc.getWorld().equals(world)) return false;
        return bounds.contains(loc.toVector());
    }

    public boolean isAtOwnBase(Location loc, Team team) {
        Location base = getBase(team);
        if (base == null) return false;
        return base.getWorld().equals(loc.getWorld()) && base.distanceSquared(loc) <= 4;
    }

    public void saveToConfig(ConfigurationSection section) {
        section.set("world", world.getName());
        saveLocation(section, "pos1", pos1);
        saveLocation(section, "pos2", pos2);
        saveLocation(section, "baseAzul", baseAzul);
        saveLocation(section, "baseVermelho", baseVermelho);
        saveLocation(section, "spawnAzul", spawnAzul);
        saveLocation(section, "spawnVermelho", spawnVermelho);
        saveLocation(section, "lobby", lobby);
    }

    public void loadFromConfig(ConfigurationSection section) {
        pos1 = loadLocation(section, "pos1");
        pos2 = loadLocation(section, "pos2");
        baseAzul = loadLocation(section, "baseAzul");
        baseVermelho = loadLocation(section, "baseVermelho");
        spawnAzul = loadLocation(section, "spawnAzul");
        spawnVermelho = loadLocation(section, "spawnVermelho");
        lobby = loadLocation(section, "lobby");
        if (hasBothPositions()) buildBoundsFromPositions();
    }

    private void saveLocation(ConfigurationSection section, String path, Location loc) {
        if (loc == null) return;
        section.set(path + ".x", loc.getX());
        section.set(path + ".y", loc.getY());
        section.set(path + ".z", loc.getZ());
        section.set(path + ".yaw", (double) loc.getYaw());
        section.set(path + ".pitch", (double) loc.getPitch());
    }

    private Location loadLocation(ConfigurationSection section, String path) {
        if (!section.contains(path)) return null;
        double x = section.getDouble(path + ".x");
        double y = section.getDouble(path + ".y");
        double z = section.getDouble(path + ".z");
        float yaw = (float) section.getDouble(path + ".yaw", 0);
        float pitch = (float) section.getDouble(path + ".pitch", 0);
        return new Location(world, x, y, z, yaw, pitch);
    }
}
