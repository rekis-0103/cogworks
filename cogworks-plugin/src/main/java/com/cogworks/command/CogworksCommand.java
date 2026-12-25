package com.cogworks.command;

import com.cogworks.core.CogworksItems;
import com.cogworks.kinetic.KineticBlockType;
import com.cogworks.kinetic.KineticWorldManager;
import com.cogworks.resourcepack.EmbeddedResourcePackServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles /cogworks (alias /cw, /create) commands for testing, kits, giving items, and debugging.
 */
public final class CogworksCommand implements CommandExecutor, TabCompleter {

    private final CogworksItems items;
    private final KineticWorldManager worldManager;
    private final EmbeddedResourcePackServer packServer;

    public CogworksCommand(
            CogworksItems items,
            KineticWorldManager worldManager,
            EmbeddedResourcePackServer packServer
    ) {
        this.items = items;
        this.worldManager = worldManager;
        this.packServer = packServer;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "kit" -> handleKit(sender);
            case "give" -> handleGive(sender, args);
            case "pack" -> handlePack(sender, args);
            case "debug" -> handleDebug(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== Cogworks (Create Mod for Vanilla) ===", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/cogworks kit", NamedTextColor.YELLOW)
                .append(Component.text(" - Ambil Starter Kit Kinetik lengkap untuk testing", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks give <item|all> [jumlah] [player]", NamedTextColor.YELLOW)
                .append(Component.text(" - Berikan item Cogworks", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks pack [reload]", NamedTextColor.YELLOW)
                .append(Component.text(" - Kirim ulang atau reload Resource Pack", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks debug", NamedTextColor.YELLOW)
                .append(Component.text(" - Cek status jaringan kinetik & resource pack server", NamedTextColor.GRAY)));
    }

    private void handleKit(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Command /cogworks kit hanya untuk player.", NamedTextColor.RED));
            return;
        }
        player.getInventory().addItem(
                items.createItem(CogworksItems.ID_WRENCH, 1),
                items.createItem(CogworksItems.ID_ENGINEERS_GOGGLES, 1),
                items.createBlockItem(KineticBlockType.WATER_WHEEL, 4),
                items.createBlockItem(KineticBlockType.LARGE_WATER_WHEEL, 2),
                items.createBlockItem(KineticBlockType.HAND_CRANK, 2),
                items.createBlockItem(KineticBlockType.CREATIVE_MOTOR, 2),
                items.createBlockItem(KineticBlockType.SHAFT, 32),
                items.createBlockItem(KineticBlockType.COGWHEEL, 16),
                items.createBlockItem(KineticBlockType.LARGE_COGWHEEL, 16),
                items.createBlockItem(KineticBlockType.GEARBOX, 8),
                items.createBlockItem(KineticBlockType.VERTICAL_GEARBOX, 4),
                items.createBlockItem(KineticBlockType.CLUTCH, 4),
                items.createBlockItem(KineticBlockType.GEARSHIFT, 4),
                items.createBlockItem(KineticBlockType.MILLSTONE, 4),
                new ItemStack(Material.WATER_BUCKET, 1),
                new ItemStack(Material.LEVER, 4),
                new ItemStack(Material.WHEAT, 16)
        );
        player.sendMessage(Component.text("Starter Kit Cogworks Phase 1 diberikan! Pakai Engineer's Goggles di kepala untuk melihat RPM & SU.", NamedTextColor.GREEN));
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Gunakan: /cogworks give <item|all> [jumlah] [player]", NamedTextColor.YELLOW));
            return;
        }

        String itemId = args[1].toLowerCase();
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Jumlah tidak valid: " + args[2], NamedTextColor.RED));
                return;
            }
        }

        Player target;
        if (args.length >= 4) {
            target = Bukkit.getPlayerExact(args[3]);
            if (target == null) {
                sender.sendMessage(Component.text("Player tidak ditemukan: " + args[3], NamedTextColor.RED));
                return;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            sender.sendMessage(Component.text("Sebutkan nama player dari console.", NamedTextColor.RED));
            return;
        }

        if ("all".equals(itemId)) {
            for (String id : items.allIds()) {
                ItemStack stack = items.createItem(id, amount);
                if (stack != null) {
                    target.getInventory().addItem(stack);
                }
            }
            sender.sendMessage(Component.text("Semua item Cogworks diberikan ke " + target.getName() + ".", NamedTextColor.GREEN));
            return;
        }

        ItemStack stack = items.createItem(itemId, amount);
        if (stack == null) {
            sender.sendMessage(Component.text("Item tidak dikenal: " + itemId, NamedTextColor.RED));
            return;
        }

        target.getInventory().addItem(stack);
        sender.sendMessage(Component.text("Diberikan " + amount + "x " + itemId + " ke " + target.getName() + ".", NamedTextColor.GREEN));
    }

    private void handlePack(CommandSender sender, String[] args) {
        if (args.length >= 2 && "reload".equalsIgnoreCase(args[1])) {
            if (!sender.hasPermission("cogworks.admin")) {
                sender.sendMessage(Component.text("Butuh izin cogworks.admin.", NamedTextColor.RED));
                return;
            }
            if (packServer.reloadPack()) {
                sender.sendMessage(packServer.statusMessage());
                for (Player online : Bukkit.getOnlinePlayers()) {
                    packServer.sendToPlayer(online);
                }
            } else {
                sender.sendMessage(Component.text("Gagal me-reload resource pack.", NamedTextColor.RED));
            }
            return;
        }

        if (sender instanceof Player player) {
            packServer.sendToPlayer(player);
            player.sendMessage(Component.text("Mengirim ulang Resource Pack Cogworks...", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(packServer.statusMessage());
        }
    }

    private void handleDebug(CommandSender sender) {
        sender.sendMessage(Component.text("=== Cogworks Debug ===", NamedTextColor.GOLD));
        sender.sendMessage(packServer.statusMessage());
        Bukkit.getWorlds().forEach(world ->
                sender.sendMessage(Component.text("• " + worldManager.debugSummary(world), NamedTextColor.AQUA))
        );
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return filterPrefix(List.of("kit", "give", "pack", "debug"), args[0]);
        }
        if (args.length == 2 && "give".equalsIgnoreCase(args[0])) {
            List<String> ids = new ArrayList<>(items.allIds());
            ids.add("all");
            return filterPrefix(ids, args[1]);
        }
        if (args.length == 2 && "pack".equalsIgnoreCase(args[0])) {
            return filterPrefix(List.of("reload"), args[1]);
        }
        if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            return filterPrefix(List.of("1", "8", "16", "32", "64"), args[2]);
        }
        if (args.length == 4 && "give".equalsIgnoreCase(args[0])) {
            return filterPrefix(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[3]);
        }
        return List.of();
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(lower)).toList();
    }
}
