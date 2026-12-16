package xyz.duckycash.ssk;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class SSKPlugin extends JavaPlugin implements Listener, TabExecutor {
    private PlayerWorldStore store;
    private RandomSpawnService spawnService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        store = new PlayerWorldStore(new File(getDataFolder(), "player-data.yml"), getLogger());
        spawnService = new RandomSpawnService(this);
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("ssk"), "Command 'ssk' is missing from plugin.yml").setExecutor(this);
        getCommand("ssk").setTabCompleter(this);
        getLogger().info("Stop Spawn Kills 1.0.0 enabled.");
    }

    @Override
    public void onDisable() {
        if (store != null) store.save();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scheduleFirstEntryCheck(player, player.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        scheduleFirstEntryCheck(player, player.getWorld());
    }

    private void scheduleFirstEntryCheck(Player player, World expectedWorld) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !player.getWorld().equals(expectedWorld)) return;
                if (!isWorldEnabled(expectedWorld)) return;
                if (store.hasVisited(player.getUniqueId(), expectedWorld.getUID())) return;
                attemptFirstSpawn(player, expectedWorld);
            }
        }.runTaskLater(this, 1L);
    }

    private void attemptFirstSpawn(Player player, World world) {
        Location destination = spawnService.findSafeLocation(world);
        if (destination == null) {
            player.sendMessage(message("no-safe-location"));
            getLogger().warning("No safe random spawn found for " + player.getName() + " in world " + world.getName());
            return;
        }
        if (player.teleport(destination)) {
            store.markVisited(player.getUniqueId(), world.getUID());
            player.sendMessage(message("randomized"));
        }
    }

    boolean isWorldEnabled(World world) {
        return getConfig().getBoolean("worlds." + world.getName() + ".enabled", false);
    }

    private String message(String key) {
        String prefix = getConfig().getString("messages.prefix", "&8[&6SSK&8] &r");
        String body = getConfig().getString("messages." + key, "");
        return ChatColor.translateAlternateColorCodes('&', prefix + body);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("ssk.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.GOLD + "Stop Spawn Kills " + getDescription().getVersion());
            sender.sendMessage(ChatColor.YELLOW + "/ssk reload " + ChatColor.GRAY + "- Reload configuration");
            sender.sendMessage(ChatColor.YELLOW + "/ssk info " + ChatColor.GRAY + "- Show current world settings");
            sender.sendMessage(ChatColor.YELLOW + "/ssk test [player] " + ChatColor.GRAY + "- Test a random spawn");
            sender.sendMessage(ChatColor.YELLOW + "/ssk setworld " + ChatColor.GRAY + "- Enable random spawning in this world");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "Stop Spawn Kills configuration reloaded.");
            }
            case "info" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Run this command in-game to inspect a world.");
                    return true;
                }
                World world = player.getWorld();
                String path = "worlds." + world.getName() + ".";
                sender.sendMessage(ChatColor.GOLD + "SSK settings for " + world.getName());
                sender.sendMessage(ChatColor.GRAY + "Enabled: " + ChatColor.WHITE + getConfig().getBoolean(path + "enabled", false));
                sender.sendMessage(ChatColor.GRAY + "Radius: " + ChatColor.WHITE + getConfig().getInt(path + "min-radius", 0) + " - " + getConfig().getInt(path + "max-radius", 0));
                sender.sendMessage(ChatColor.GRAY + "Shape: " + ChatColor.WHITE + getConfig().getString(path + "shape", "CIRCLE"));
            }
            case "setworld" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Run this command in-game while standing in the target world.");
                    return true;
                }
                String path = "worlds." + player.getWorld().getName() + ".";
                if (getConfig().getConfigurationSection(path) == null) {
                    getConfig().set(path + "min-radius", 1000);
                    getConfig().set(path + "max-radius", 10000);
                    getConfig().set(path + "shape", "CIRCLE");
                    getConfig().set(path + "safe-location.max-attempts", 80);
                    getConfig().set(path + "safe-location.avoid-water", true);
                    getConfig().set(path + "safe-location.avoid-lava", true);
                    getConfig().set(path + "safe-location.avoid-fire", true);
                    getConfig().set(path + "safe-location.avoid-damaging-blocks", true);
                }
                getConfig().set(path + "enabled", true);
                saveConfig();
                sender.sendMessage(ChatColor.GREEN + "Random first spawns enabled for world " + player.getWorld().getName() + ".");
            }
            case "test" -> {
                Player target;
                if (args.length >= 2) {
                    target = getServer().getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage(ChatColor.RED + "That player is not online.");
                        return true;
                    }
                } else if (sender instanceof Player player) {
                    target = player;
                } else {
                    sender.sendMessage(ChatColor.RED + "Usage: /ssk test <player>");
                    return true;
                }
                if (!isWorldEnabled(target.getWorld())) {
                    sender.sendMessage(ChatColor.RED + "Random spawning is not enabled in " + target.getWorld().getName() + ". Use /ssk setworld there first.");
                    return true;
                }
                Location destination = spawnService.findSafeLocation(target.getWorld());
                if (destination == null) {
                    sender.sendMessage(ChatColor.RED + "No safe location found. Check the world border and radius settings.");
                    return true;
                }
                target.teleport(destination);
                sender.sendMessage(ChatColor.GREEN + "Test spawn sent to " + target.getName() + ". First-entry history was not changed.");
            }
            default -> sender.sendMessage(ChatColor.RED + "Unknown subcommand. Use /ssk for help.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "info", "test", "setworld").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("test")) {
            List<String> names = new ArrayList<>();
            getServer().getOnlinePlayers().forEach(player -> names.add(player.getName()));
            return names.stream().filter(name -> name.toLowerCase(Locale.ROOT)
                    .startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }
}
