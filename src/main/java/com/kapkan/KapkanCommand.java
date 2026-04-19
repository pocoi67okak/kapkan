package com.kapkan;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class KapkanCommand implements CommandExecutor, TabCompleter {

    private final KapkanPlugin plugin;
    private final TrapManager trapManager;

    public KapkanCommand(KapkanPlugin plugin, TrapManager trapManager) {
        this.plugin = plugin;
        this.trapManager = trapManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> handleGive(sender, args);
            case "clear" -> handleClear(sender, args);
            case "release" -> handleRelease(sender, args);
            default -> sendHelp(sender);
        }

        return true;
    }

    // ─── /kapkan give <player> [amount] ─────────────────────

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kapkan.admin")) {
            sender.sendMessage("§c[Капкан] §7Недостаточно прав!");
            return;
        }

        if (args.length < 2) {
            sender.sendMessage("§c[Капкан] §7Использование: §e/kapkan give <игрок> [кол-во]");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§c[Капкан] §7Игрок §e" + args[1] + " §7не найден или оффлайн!");
            return;
        }

        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
                if (amount < 1 || amount > 64) {
                    sender.sendMessage("§c[Капкан] §7Количество должно быть от 1 до 64!");
                    return;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage("§c[Капкан] §7Неверное количество: §e" + args[2]);
                return;
            }
        }

        ItemStack trapItem = trapManager.createTrapItem(amount);
        target.getInventory().addItem(trapItem);

        sender.sendMessage("§6[Капкан] §7Выдано §e" + amount + " §7капкан(ов) игроку §a" + target.getName());
        target.sendMessage("§6[Капкан] §7Вы получили §e" + amount + " §7капкан(ов)!");
    }

    // ─── /kapkan clear [radius] ────────────────────────────

    private void handleClear(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kapkan.admin")) {
            sender.sendMessage("§c[Капкан] §7Недостаточно прав!");
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c[Капкан] §7Эта команда доступна только игрокам!");
            return;
        }

        double radius = 50;
        if (args.length >= 2) {
            try {
                radius = Double.parseDouble(args[1]);
                if (radius <= 0 || radius > 500) {
                    sender.sendMessage("§c[Капкан] §7Радиус должен быть от 1 до 500!");
                    return;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage("§c[Капкан] §7Неверный радиус: §e" + args[1]);
                return;
            }
        }

        int removed = trapManager.clearTraps(player.getLocation(), radius);
        sender.sendMessage("§6[Капкан] §7Удалено §e" + removed + " §7капкан(ов) в радиусе §e" + (int) radius + " §7блоков.");
    }

    // ─── /kapkan release <player> ──────────────────────────

    private void handleRelease(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kapkan.admin")) {
            sender.sendMessage("§c[Капкан] §7Недостаточно прав!");
            return;
        }

        if (args.length < 2) {
            sender.sendMessage("§c[Капкан] §7Использование: §e/kapkan release <игрок>");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§c[Капкан] §7Игрок §e" + args[1] + " §7не найден или оффлайн!");
            return;
        }

        if (!trapManager.isTrapped(target)) {
            sender.sendMessage("§c[Капкан] §7Игрок §e" + target.getName() + " §7не в капкане!");
            return;
        }

        trapManager.releaseTrap(target);
        sender.sendMessage("§6[Капкан] §7Игрок §a" + target.getName() + " §7освобождён из капкана!");
    }

    // ─── Help ──────────────────────────────────────────────

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("§6§l  ⛓ Капкан §8— §7Команды");
        sender.sendMessage("§8  ─────────────────────────");
        sender.sendMessage("§e  /kapkan give <игрок> [кол-во] §8— §7Выдать капкан");
        sender.sendMessage("§e  /kapkan clear [радиус] §8— §7Удалить капканы");
        sender.sendMessage("§e  /kapkan release <игрок> §8— §7Освободить игрока");
        sender.sendMessage("");
    }

    // ─── Tab Complete ──────────────────────────────────────

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("give", "clear", "release"));
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("release")) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    completions.add(player.getName());
                }
            }
        }

        // Filter by what's already typed
        String lastArg = args[args.length - 1].toLowerCase();
        completions.removeIf(s -> !s.toLowerCase().startsWith(lastArg));

        return completions;
    }
}
