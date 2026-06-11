package br.ctf.kit;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.List;

public class Kit {
    private final String id;
    private final String name;
    private final String description;
    private final String icon;
    private final List<String> itemStrings;

    public Kit(String id, String name, String description, String icon, List<String> itemStrings) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.icon = icon;
        this.itemStrings = itemStrings;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getIcon() { return icon; }
    public List<String> getItemStrings() { return itemStrings; }

    public void apply(Player player) {
        player.getInventory().clear();
        player.getInventory().setHelmet(null);
        player.getInventory().setChestplate(null);
        player.getInventory().setLeggings(null);
        player.getInventory().setBoots(null);
        for (String itemStr : itemStrings) {
            String[] parts = itemStr.split(" ");
            if (parts.length >= 2) {
                String materialName = parts[0];
                int amount = Integer.parseInt(parts[1]);
                ItemStack item = new ItemStack(
                    org.bukkit.Material.valueOf(materialName), amount);
                if (materialName.endsWith("_HELMET") || materialName.equals("LEATHER_HELMET")) {
                    player.getInventory().setHelmet(item);
                } else if (materialName.endsWith("_CHESTPLATE") || materialName.equals("LEATHER_CHESTPLATE")) {
                    player.getInventory().setChestplate(item);
                } else if (materialName.endsWith("_LEGGINGS") || materialName.equals("LEATHER_LEGGINGS")) {
                    player.getInventory().setLeggings(item);
                } else if (materialName.endsWith("_BOOTS") || materialName.equals("LEATHER_BOOTS")) {
                    player.getInventory().setBoots(item);
                } else {
                    player.getInventory().addItem(item);
                }
            }
        }
        player.updateInventory();
    }
}
