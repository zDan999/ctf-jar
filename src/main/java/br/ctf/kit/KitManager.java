package br.ctf.kit;

import br.ctf.CTFPlugin;
import br.ctf.config.ConfigManager;
import br.ctf.game.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

public class KitManager implements Listener {
    private final CTFPlugin plugin;
    private final Map<UUID, Kit> playerKits = new HashMap<>();
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private final Map<UUID, Boolean> kitLocked = new HashMap<>();

    public KitManager(CTFPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void loadKits() {
        kits.clear();
        ConfigManager cfg = plugin.getConfigManager();
        Set<String> kitNames = plugin.getConfig().getConfigurationSection("kits").getKeys(false);
        for (String id : kitNames) {
            kits.put(id, new Kit(
                id,
                cfg.getKitName(id),
                cfg.getKitDescription(id),
                cfg.getKitIcon(id),
                cfg.getKitItems(id)
            ));
        }
    }

    public Kit getKit(String id) { return kits.get(id); }
    public Collection<Kit> getAllKits() { return kits.values(); }

    public Kit getPlayerKit(Player player) { return playerKits.get(player.getUniqueId()); }
    public void setPlayerKit(Player player, Kit kit) { playerKits.put(player.getUniqueId(), kit); }

    public boolean isKitLocked(Player player) { return kitLocked.getOrDefault(player.getUniqueId(), false); }
    public void setKitLocked(Player player, boolean locked) { kitLocked.put(player.getUniqueId(), locked); }

    public void applyKitToPlayer(Player player) {
        Kit kit = playerKits.get(player.getUniqueId());
        if (kit != null) kit.apply(player);
    }

    public void openMenu(Player player) {
        GameManager gm = plugin.getGameManager();
        boolean inGame = gm.isInGame(player);
        boolean isAdmin = player.isOp() || player.hasPermission("ctf.admin");

        int rows = 3 + kits.size();
        if (rows > 6) rows = 6;

        Inventory inv = Bukkit.createInventory(null, rows * 9,
                "§8Selecione seu Kit");

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        borderMeta.setDisplayName(" ");
        border.setItemMeta(borderMeta);

        for (int i = 0; i < rows * 9; i++) {
            inv.setItem(i, border);
        }

        int slot = 9;
        for (Kit kit : kits.values()) {
            ItemStack icon = new ItemStack(Material.valueOf(kit.getIcon()));
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName("§e§l" + kit.getName());

            List<String> lore = new ArrayList<>();
            lore.add("§7" + kit.getDescription());
            lore.add("");

            List<String> items = kit.getItemStrings();
            if (items != null && !items.isEmpty()) {
                lore.add("§6Itens do kit:");
                for (String itemStr : items) {
                    String[] parts = itemStr.split(" ");
                    if (parts.length >= 2) {
                        String nome = translateItem(parts[0]);
                        lore.add(" §8- §f" + nome + " §7x" + parts[1]);
                    }
                }
            }

            lore.add("");
            if (inGame) {
                if (isKitLocked(player)) {
                    lore.add("§c§lTRAVADO §7(até fim da partida)");
                } else {
                    Kit current = getPlayerKit(player);
                    if (current != null && current.getId().equals(kit.getId())) {
                        lore.add("§a✔ §a§lSELECIONADO");
                    } else {
                        lore.add("§eClique para selecionar!");
                    }
                }
            } else if (isAdmin) {
                lore.add("§7Você não está no evento.");
                lore.add("§7Edit os kits em §econfig.yml");
                lore.add("§7Depois use §e/ctf reload");
            } else {
                lore.add("§7Entre no evento para");
                lore.add("§7escolher um kit!");
            }

            meta.setLore(lore);
            icon.setItemMeta(meta);
            inv.setItem(slot++, icon);

            if ((slot + 1) % 9 == 0) slot += 2;
        }

        if (inGame && isKitLocked(player)) {
            ItemStack lockedInfo = new ItemStack(Material.BARRIER);
            ItemMeta lockMeta = lockedInfo.getItemMeta();
            lockMeta.setDisplayName("§c§lKIT TRAVADO");
            lockMeta.setLore(List.of("§7O kit só pode ser trocado",
                    "§7antes da partida começar."));
            lockedInfo.setItemMeta(lockMeta);
            inv.setItem(inv.getSize() - 1, lockedInfo);
        }

        player.openInventory(inv);
    }

    private static final Map<String, String> ITEM_TRANSLATION = new HashMap<>();
    static {
        ITEM_TRANSLATION.put("IRON_SWORD", "Espada de Ferro");
        ITEM_TRANSLATION.put("IRON_AXE", "Machado de Ferro");
        ITEM_TRANSLATION.put("SHIELD", "Escudo");
        ITEM_TRANSLATION.put("IRON_HELMET", "Capacete de Ferro");
        ITEM_TRANSLATION.put("IRON_CHESTPLATE", "Peitoral de Ferro");
        ITEM_TRANSLATION.put("IRON_LEGGINGS", "Calças de Ferro");
        ITEM_TRANSLATION.put("IRON_BOOTS", "Botas de Ferro");
        ITEM_TRANSLATION.put("LEATHER_HELMET", "Capacete de Couro");
        ITEM_TRANSLATION.put("LEATHER_CHESTPLATE", "Peitoral de Couro");
        ITEM_TRANSLATION.put("LEATHER_LEGGINGS", "Calças de Couro");
        ITEM_TRANSLATION.put("LEATHER_BOOTS", "Botas de Couro");
        ITEM_TRANSLATION.put("MUSHROOM_STEW", "Sopa de Cogumelo");
        ITEM_TRANSLATION.put("BOW", "Arco");
        ITEM_TRANSLATION.put("ARROW", "Flecha");
        ITEM_TRANSLATION.put("STONE_SWORD", "Espada de Pedra");
        ITEM_TRANSLATION.put("GOLDEN_APPLE", "Maçã Dourada");
        ITEM_TRANSLATION.put("COOKED_BEEF", "Bife Cozido");
        ITEM_TRANSLATION.put("COOKED_PORKCHOP", "Costeleta Cozida");
        ITEM_TRANSLATION.put("BREAD", "Pão");
    }

    private String translateItem(String materialName) {
        return ITEM_TRANSLATION.getOrDefault(materialName, materialName);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals("§8Selecione seu Kit")) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) return;

        GameManager gm = plugin.getGameManager();
        if (!gm.isInGame(player)) {
            player.sendMessage("§cEntre no evento com /ctf entrar para escolher um kit!");
            return;
        }

        if (isKitLocked(player)) {
            player.sendMessage("§cVocê não pode trocar de kit durante a partida!");
            return;
        }

        ItemStack currentItem = event.getCurrentItem();
        if (currentItem.getType() == Material.GRAY_STAINED_GLASS_PANE
                || currentItem.getType() == Material.BARRIER) return;

        Kit current = null;
        String currentKitId = null;
        if (getPlayerKit(player) != null) {
            currentKitId = getPlayerKit(player).getId();
        }

        for (Kit kit : kits.values()) {
            String expectedName = "§e§l" + kit.getName();
            if (currentItem.hasItemMeta() && currentItem.getItemMeta().hasDisplayName()
                    && currentItem.getItemMeta().getDisplayName().equals(expectedName)) {
                if (currentKitId != null && currentKitId.equals(kit.getId())) {
                    player.sendMessage("§eVocê já está usando este kit!");
                    return;
                }
                setPlayerKit(player, kit);
                player.sendMessage("§aKit selecionado: " + kit.getName());
                player.closeInventory();
                return;
            }
        }
    }
}
