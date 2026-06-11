package br.ctf.command;

import br.ctf.CTFPlugin;
import br.ctf.game.Arena;
import br.ctf.game.GameManager;
import br.ctf.game.Team;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class CTFCommand implements CommandExecutor, TabCompleter {
    private final CTFPlugin plugin;

    public CTFCommand(CTFPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§6§l=== CTF - Roube a Bandeira ===");
            sender.sendMessage("§e/ctf entrar §7- Entrar no evento");
            sender.sendMessage("§e/ctf sair §7- Sair do evento");
            sender.sendMessage("§e/ctf menu §7- Abrir menu de kits");
            sender.sendMessage("§e/ctf placar §7- Ver pontuação");
            sender.sendMessage("§e/ctf top §7- Ranking de pontuadores");
            sender.sendMessage("§7--- Admin ---");
            sender.sendMessage("§e/ctf iniciar §7- Iniciar partida");
            sender.sendMessage("§e/ctf parar §7- Parar partida");
            sender.sendMessage("§e/ctf pos1 / pos2 §7- Marcar área da arena");
            sender.sendMessage("§e/ctf baseazul / basevermelho §7- Marca onde fica a bandeira");
            sender.sendMessage("§e/ctf spawnazul / spawnvermelho §7- Marca onde o time nasce");
            sender.sendMessage("§e/ctf setlobby §7- Marcar lobby do evento");
            sender.sendMessage("§e/ctf lobby §7- Ir para o lobby");
            sender.sendMessage("§e/ctf removerarena §7- Resetar arena (limpar tudo)");
            sender.sendMessage("§e/ctf reload §7- Recarregar config");
            return true;
        }

        String sub = args[0].toLowerCase();
        GameManager gm = plugin.getGameManager();

        switch (sub) {
            case "entrar": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                gm.joinTeam(p);
                break;
            }
            case "sair": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                gm.leaveTeam(p);
                break;
            }
            case "menu": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                plugin.getKitManager().openMenu(p);
                break;
            }
            case "placar": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                if (!gm.isInGame(p)) {
                    p.sendMessage("§cVocê não está no evento!");
                    return true;
                }
                p.sendMessage("§6§lPLACAR");
                p.sendMessage("§9Azul: §f" + gm.getScore(Team.AZUL));
                p.sendMessage("§cVermelho: §f" + gm.getScore(Team.VERMELHO));
                break;
            }
            case "top": {
                sender.sendMessage(gm.getTopPlayers(10));
                break;
            }
            case "iniciar": {
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                gm.startGame();
                break;
            }
            case "parar": {
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                gm.stopGame();
                break;
            }
            case "pos1":
            case "pos2": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                Arena arena = gm.getArena();
                if (arena == null) {
                    arena = new Arena(p.getWorld());
                    gm.setArena(arena);
                }
                Location loc = p.getLocation();
                if (sub.equals("pos1")) {
                    arena.setPos1(loc);
                    sender.sendMessage("§aPosição 1 marcada!");
                } else {
                    arena.setPos2(loc);
                    sender.sendMessage("§aPosição 2 marcada!");
                }
                if (arena.hasBothPositions()) {
                    arena.buildBoundsFromPositions();
                    gm.saveArena();
                    sender.sendMessage("§aÁrea da arena definida!");
                }
                break;
            }
            case "baseazul":
                setBase(sender, Team.AZUL);
                break;
            case "basevermelho":
                setBase(sender, Team.VERMELHO);
                break;
            case "spawnazul":
                setSpawn(sender, Team.AZUL);
                break;
            case "spawnvermelho":
                setSpawn(sender, Team.VERMELHO);
                break;
            case "setlobby": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                Arena arena = gm.getArena();
                if (arena == null) {
                    arena = new Arena(p.getWorld());
                    gm.setArena(arena);
                }
                arena.setLobby(p.getLocation());
                gm.saveArena();
                sender.sendMessage("§aLobby definido!");
                break;
            }
            case "lobby": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                Arena arena = gm.getArena();
                if (arena == null || arena.getLobby() == null) {
                    sender.sendMessage("§cO lobby não foi definido!");
                    return true;
                }
                p.teleport(arena.getLobby());
                p.sendMessage("§aTeleportado para o lobby!");
                break;
            }
            case "removerarena": {
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                gm.resetArena();
                sender.sendMessage("§aArena resetada! Use /ctf pos1 e /ctf pos2 para configurar de novo.");
                break;
            }
            case "definirequipe": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§cUse: /ctf definirequipe <azul|vermelho>");
                    return true;
                }
                Team team;
                if (args[1].equalsIgnoreCase("azul")) team = Team.AZUL;
                else if (args[1].equalsIgnoreCase("vermelho")) team = Team.VERMELHO;
                else { sender.sendMessage("§cTime inválido! Use azul ou vermelho."); return true; }
                setBase(sender, team);
                break;
            }
            case "definirena": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("§cApenas jogadores podem usar este comando!");
                    return true;
                }
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("§cUse: /ctf definirena <x1> <y1> <z1> <x2> <y2> <z2>");
                    sender.sendMessage("§7Ou fique em um canto e use: /ctf definirena <x2> <y2> <z2>");
                    return true;
                }
                try {
                    double x1, y1, z1, x2, y2, z2;
                    if (args.length >= 7) {
                        x1 = Double.parseDouble(args[1]);
                        y1 = Double.parseDouble(args[2]);
                        z1 = Double.parseDouble(args[3]);
                        x2 = Double.parseDouble(args[4]);
                        y2 = Double.parseDouble(args[5]);
                        z2 = Double.parseDouble(args[6]);
                    } else {
                        Location loc = p.getLocation();
                        x1 = loc.getX();
                        y1 = loc.getY();
                        z1 = loc.getZ();
                        x2 = Double.parseDouble(args[1]);
                        y2 = Double.parseDouble(args[2]);
                        z2 = Double.parseDouble(args[3]);
                    }
                    Arena arena = gm.getArena();
                    if (arena == null) {
                        arena = new Arena(p.getWorld());
                        gm.setArena(arena);
                    }
                    org.bukkit.util.BoundingBox bounds = new org.bukkit.util.BoundingBox(
                            Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                            Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
                    arena.setBounds(bounds);
                    gm.saveArena();
                    sender.sendMessage("§aArena definida com sucesso!");
                } catch (NumberFormatException e) {
                    sender.sendMessage("§cCoordenadas inválidas!");
                }
                break;
            }
            case "reload": {
                if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
                    sender.sendMessage("§cSem permissão!");
                    return true;
                }
                plugin.getConfigManager().reload();
                plugin.getKitManager().loadKits();
                sender.sendMessage("§aConfiguração recarregada!");
                break;
            }
            default:
                sender.sendMessage("§cComando desconhecido! Use /ctf para ajuda.");
        }
        return true;
    }

    private void setBase(CommandSender sender, Team team) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("§cApenas jogadores podem usar este comando!");
            return;
        }
        if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
            sender.sendMessage("§cSem permissão!");
            return;
        }
        GameManager gm = plugin.getGameManager();
        Arena arena = gm.getArena();
        if (arena == null) {
            sender.sendMessage("§cMarque /ctf pos1 primeiro para criar a arena!");
            return;
        }
        Location loc = p.getLocation();
        arena.setBase(team, loc.clone());
        p.getWorld().getBlockAt(loc).setType(
                team == Team.AZUL ? org.bukkit.Material.BLUE_BANNER : org.bukkit.Material.RED_BANNER);
        gm.saveArena();
        sender.sendMessage("§aBase do time " + team.getChatColor() + team.getDisplayName()
                + " §adefinida! (local da bandeira)");
    }

    private void setSpawn(CommandSender sender, Team team) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("§cApenas jogadores podem usar este comando!");
            return;
        }
        if (!sender.hasPermission("ctf.admin") && !sender.isOp()) {
            sender.sendMessage("§cSem permissão!");
            return;
        }
        GameManager gm = plugin.getGameManager();
        Arena arena = gm.getArena();
        if (arena == null) {
            sender.sendMessage("§cMarque /ctf pos1 primeiro para criar a arena!");
            return;
        }
        arena.setSpawn(team, p.getLocation());
        gm.saveArena();
        sender.sendMessage("§aSpawn do time " + team.getChatColor() + team.getDisplayName()
                + " §adefinido! (local que o time nasce)");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.addAll(List.of("entrar", "sair", "menu", "placar", "top",
                    "iniciar", "parar", "pos1", "pos2", "baseazul", "basevermelho",
                    "spawnazul", "spawnvermelho", "setlobby", "lobby",
                    "removerarena", "definirena", "definirequipe", "reload"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("definirequipe")) {
            completions.addAll(List.of("azul", "vermelho"));
        }
        return completions;
    }
}
