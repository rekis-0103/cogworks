package me.rekis.cogworks.command;

import me.rekis.cogworks.core.CogworksItems;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.machine.MachineRuntimeManager;
import me.rekis.cogworks.resourcepack.ResourcePackService;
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
 * Main /cogworks command supporting starter kits, item giving, resource pack reload, debug, and Spark benchmarks.
 */
public final class CogworksCommand implements CommandExecutor, TabCompleter {

    private final CogworksItems items;
    private final MachineRuntimeManager manager;
    private final ResourcePackService packService;

    public CogworksCommand(
            CogworksItems items,
            MachineRuntimeManager manager,
            ResourcePackService packService
    ) {
        this.items = items;
        this.manager = manager;
        this.packService = packService;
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

        switch (args[0].toLowerCase()) {
            case "kit" -> handleKit(sender);
            case "give" -> handleGive(sender, args);
            case "pack" -> handlePack(sender, args);
            case "debug" -> handleDebug(sender);
            case "bench" -> handleBench(sender, args);
            case "credits" -> handleCredits(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== Gearhaven: Cogworks (Mechanical MVP) ===", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/cogworks kit", NamedTextColor.YELLOW)
                .append(Component.text(" - Ambil Starter Kit Phase 1 (Kinetics, Millstone, Press, Depot)", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks give <item|all> [jumlah] [player]", NamedTextColor.YELLOW)
                .append(Component.text(" - Berikan item Cogworks", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks pack [reload]", NamedTextColor.YELLOW)
                .append(Component.text(" - Kirim ulang atau reload Resource Pack", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks debug", NamedTextColor.YELLOW)
                .append(Component.text(" - Status jaringan kinetik & resource pack", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks bench <spawn <n>|clear>", NamedTextColor.YELLOW)
                .append(Component.text(" - Spawn/bersihkan grid benchmark untuk Spark MSPT", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/cogworks credits", NamedTextColor.YELLOW)
                .append(Component.text(" - Kredit & atribusi resmi Create Mod", NamedTextColor.GRAY)));
    }

    private void handleCredits(CommandSender sender) {
        sender.sendMessage(Component.text("=== Gearhaven: Cogworks — Credits & Attribution ===", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("• Inspired by: ", NamedTextColor.GRAY)
                .append(Component.text("Create Mod", NamedTextColor.YELLOW))
                .append(Component.text(" by ", NamedTextColor.GRAY))
                .append(Component.text("simibubi & The Create Team", NamedTextColor.AQUA)));
        sender.sendMessage(Component.text("• Create Mod Repository: ", NamedTextColor.GRAY)
                .append(Component.text("https://github.com/Creators-of-Create/Create", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("• License Notice: ", NamedTextColor.GRAY)
                .append(Component.text("Create source code is MIT; all Cogworks textures, 3D JSON models, and PaperMC implementation are 100% original.", NamedTextColor.GREEN)));
        sender.sendMessage(Component.text("• Registered Create-named items & blocks: ", NamedTextColor.GRAY)
                .append(Component.text(items.totalRegisteredCount() + " items", NamedTextColor.GOLD)));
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
                items.createBlockItem(KineticBlockType.CLUTCH, 4),
                items.createBlockItem(KineticBlockType.GEARSHIFT, 4),
                items.createBlockItem(KineticBlockType.MILLSTONE, 2),
                items.createBlockItem(KineticBlockType.MECHANICAL_PRESS, 2),
                items.createBlockItem(KineticBlockType.DEPOT, 4),
                new ItemStack(Material.WATER_BUCKET, 1),
                new ItemStack(Material.IRON_ORE, 16),
                new ItemStack(Material.IRON_INGOT, 16),
                new ItemStack(Material.LEVER, 4)
        );
        player.sendMessage(Component.text(
                "Starter Kit Mechanical MVP diberikan! Uji rantai: Iron Ore -> Millstone -> Crushed Raw Iron -> Furnace -> Iron Ingot -> Depot + Mechanical Press -> Iron Sheet.",
                NamedTextColor.GREEN
        ));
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
                if (stack != null) target.getInventory().addItem(stack);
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
            if (packService.reload()) {
                sender.sendMessage(packService.statusMessage());
                Bukkit.getOnlinePlayers().forEach(packService::sendToPlayer);
            } else {
                sender.sendMessage(Component.text("Gagal me-reload resource pack.", NamedTextColor.RED));
            }
            return;
        }

        if (sender instanceof Player player) {
            packService.sendToPlayer(player);
            player.sendMessage(Component.text("Mengirim ulang Resource Pack Cogworks...", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(packService.statusMessage());
        }
    }

    private void handleDebug(CommandSender sender) {
        sender.sendMessage(Component.text("=== Cogworks Debug ===", NamedTextColor.GOLD));
        sender.sendMessage(packService.statusMessage());
        Bukkit.getWorlds().forEach(w ->
                sender.sendMessage(Component.text("• " + manager.debugSummary(w), NamedTextColor.AQUA))
        );
    }

    private void handleBench(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cogworks.admin")) {
            sender.sendMessage(Component.text("Butuh izin cogworks.admin.", NamedTextColor.RED));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Jalankan /cogworks bench dari dalam game.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Gunakan: /cogworks bench <spawn <jumlah>|clear>", NamedTextColor.YELLOW));
            return;
        }
        if ("clear".equalsIgnoreCase(args[1])) {
            int removed = manager.clearBenchmarkGrid(player.getWorld());
            player.sendMessage(Component.text("Membersihkan " + removed + " mesin benchmark.", NamedTextColor.GREEN));
            return;
        }
        if ("spawn".equalsIgnoreCase(args[1])) {
            int count = 100;
            if (args.length >= 3) {
                try {
                    count = Integer.parseInt(args[2]);
                } catch (NumberFormatException ignored) {}
            }
            int placed = manager.spawnBenchmarkGrid(player.getLocation().add(2, 0, 2), count, player.getUniqueId());
            player.sendMessage(Component.text("Benchmark: " + placed + " mesin aktif di-spawn. Jalankan Spark profiler untuk mengukur MSPT.", NamedTextColor.GREEN));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return filterPrefix(List.of("kit", "give", "pack", "debug", "bench", "credits"), args[0]);
        }
        if (args.length == 2 && "give".equalsIgnoreCase(args[0])) {
            List<String> ids = new ArrayList<>(items.allIds());
            ids.add("all");
            return filterPrefix(ids, args[1]);
        }
        if (args.length == 2 && "pack".equalsIgnoreCase(args[0])) {
            return filterPrefix(List.of("reload"), args[1]);
        }
        if (args.length == 2 && "bench".equalsIgnoreCase(args[0])) {
            return filterPrefix(List.of("spawn", "clear"), args[1]);
        }
        if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            return filterPrefix(List.of("1", "8", "16", "32", "64"), args[2]);
        }
        if (args.length == 3 && "bench".equalsIgnoreCase(args[0]) && "spawn".equalsIgnoreCase(args[1])) {
            return filterPrefix(List.of("50", "100", "200", "300"), args[2]);
        }
        return List.of();
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(lower)).toList();
    }
}
