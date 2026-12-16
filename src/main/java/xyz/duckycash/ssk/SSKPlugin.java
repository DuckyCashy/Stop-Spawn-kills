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
        new WorldConfigValidator(this).validate();
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("ssk"), "Command 'ssk' is missing from plugin.yml").setExecutor(this);
        getCommand("ssk").setTabCompleter(this);
        getLogger().info("Stop Spawn Kills " + getDescription().getVersion() + " enabled.");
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
        long delay = Math.max(1L, Math.min(200L, getConfig().getLong("teleport-delay-ticks", 2L)));
        player.getScheduler().runDelayed(this, task -> {
            if (!player.isOnline() || !player.getWorld().equals(expectedWorld)) return;
            if (!isWorldEnabled(expectedWorld)) return;
            if (store.hasVisited(player.getUniqueId(), expectedWorld.getUID())) return;
            attemptFirstSpawn(player, expectedWorld);
        }, () -> { }, delay);
    }

    private void attemptFirstSpawn(Player player, World world) {
        spawnService.findSafeLocation(world, destination ->
                player.getScheduler().run(this, task -> {
                    if (!player.isOnline() || !player.getWorld().equals(world)) return;
                    if (destination == null) {
                        player.sendMessage(message("no-safe-location", world));
                        getLogger().warning("No safe random spawn found for " + player.getName() + " in world " + world.getName());
                        return;
                    }

                    player.teleportAsync(destination).whenComplete((success, failure) ->
                            player.getScheduler().run(this, completed -> {
                                if (failure != null || !Boolean.TRUE.equals(success)) {
                                    if (failure != null) {
                                        getLogger().warning("Random spawn teleport failed for " + player.getName() + ": " + failure.getMessage());
                                    }
                                    return;
                                }
                                store.markVisited(player.getUniqueId(), world.getUID());
                                player.sendMessage(message("randomized", world));
                            }, () -> { }));
                }, () -> { }));
    }

    private void sendCommandMessage(CommandSender sender, String message) {
        if (sender instanceof Player player) {
            player.getScheduler().run(this, task -> player.sendMessage(message), () -> { });
        } else {
            sender.sendMessage(message);
        }
    }

    boolean isWorldEnabled(World world) {
        return getConfig().getBoolean("worlds." + world.getName() + ".enabled", false);
    }

    private String message(String key, World world) {
        String worldMessage = getConfig().getString("worlds." + world.getName() + ".messages." + key);
        String prefix = getConfig().getString("messages.prefix", "&8[&6SSK&8] &r");
        String body = worldMessage != null
                ? worldMessage
                : getConfig().getString("messages." + key, "");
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
            sender.sendMessage(ChatColor.YELLOW + "/ssk reset <player> [world] " + ChatColor.GRAY + "- Reset first-entry history");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> getServer().getGlobalRegionScheduler().execute(this, () -> {
                reloadConfig();
                new WorldConfigValidator(this).validate();
                sendCommandMessage(sender, ChatColor.GREEN + "Stop Spawn Kills configuration reloaded.");
            });
            case "info" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Run this command in-game to inspect a world.");
                    return true;
                }
                World world = player.getWorld();
                SpawnSettings settings = SpawnSettings.load(this, world.getName());
                sender.sendMessage(ChatColor.GOLD + "SSK settings for " + world.getName());
                sender.sendMessage(ChatColor.GRAY + "Enabled: " + ChatColor.WHITE + isWorldEnabled(world));
                sender.sendMessage(ChatColor.GRAY + "Shape: " + ChatColor.WHITE + settings.shape());
                sender.sendMessage(ChatColor.GRAY + "Center: " + ChatColor.WHITE + settings.centerX() + ", " + settings.centerZ());
                sender.sendMessage(ChatColor.GRAY + "Radius: " + ChatColor.WHITE + settings.minRadius() + " - " + settings.maxRadius());
                sender.sendMessage(ChatColor.GRAY + "Attempts: " + ChatColor.WHITE + settings.maxAttempts());
                sender.sendMessage(ChatColor.GRAY + "Y range: " + ChatColor.WHITE + settings.minY() + " - " + settings.maxY());
            }
            case "setworld" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Run this command in-game while standing in the target world.");
                    return true;
                }
                World targetWorld = player.getWorld();
                String worldName = targetWorld.getName();
                int minHeight = targetWorld.getMinHeight();
                int maxHeight = targetWorld.getMaxHeight();
                getServer().getGlobalRegionScheduler().execute(this, () -> {
                    String path = "worlds." + worldName + ".";
                    if (getConfig().getConfigurationSection(path) == null) {
                        getConfig().set(path + "center.x", 0);
                        getConfig().set(path + "center.z", 0);
                        getConfig().set(path + "min-radius", 1000);
                        getConfig().set(path + "max-radius", 10000);
                        getConfig().set(path + "shape", "CIRCLE");
                        getConfig().set(path + "randomize-yaw", true);
                        getConfig().set(path + "min-distance-from-world-spawn", 0);
                        getConfig().set(path + "safe-location.max-attempts", 120);
                        getConfig().set(path + "safe-location.min-y", minHeight);
                        getConfig().set(path + "safe-location.max-y", maxHeight - 1);
                        getConfig().set(path + "safe-location.avoid-water", true);
                        getConfig().set(path + "safe-location.avoid-lava", true);
                        getConfig().set(path + "safe-location.avoid-fire", true);
                        getConfig().set(path + "safe-location.avoid-damaging-blocks", true);
                        getConfig().set(path + "safe-location.avoid-leaves", false);
                        getConfig().set(path + "safe-location.require-sky-access", false);
                        getConfig().set(path + "safe-location.blocked-blocks", List.of());
                        getConfig().set(path + "safe-location.blocked-biomes", List.of());
                    }
                    getConfig().set(path + "enabled", true);
                    saveConfig();
                    sendCommandMessage(sender, ChatColor.GREEN + "Random first spawns enabled for world " + worldName + ".");
                });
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
                target.getScheduler().run(this, task -> {
                    if (!target.isOnline()) return;
                    World targetWorld = target.getWorld();
                    if (!isWorldEnabled(targetWorld)) {
                        target.sendMessage(ChatColor.RED + "Random spawning is not enabled in " + targetWorld.getName() + ". Use /ssk setworld there first.");
                        return;
                    }
                    spawnService.findSafeLocation(targetWorld, destination ->
                            target.getScheduler().run(this, spawnTask -> {
                                if (!target.isOnline() || !target.getWorld().equals(targetWorld)) return;
                                if (destination == null) {
                                    target.sendMessage(ChatColor.RED + "No safe location found. Check the world border and radius settings.");
                                    return;
                                }
                                target.teleportAsync(destination).whenComplete((success, failure) ->
                                        target.getScheduler().run(this, completed -> {
                                            if (failure != null || !Boolean.TRUE.equals(success)) {
                                                target.sendMessage(ChatColor.RED + "The test teleport failed or was cancelled.");
                                                return;
                                            }
                                            target.sendMessage(ChatColor.GREEN + "Test spawn completed. First-entry history was not changed.");
                                        }, () -> { }));
                            }, () -> { }));
                }, () -> { });
            }
            case "reset" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /ssk reset <player> [world]");
                    return true;
                }
                Player target = getServer().getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "That player must be online to reset their history.");
                    return true;
                }
                String requestedWorldName = args.length >= 3 ? args[2] : null;
                target.getScheduler().run(this, task -> {
                    String worldName = requestedWorldName == null ? target.getWorld().getName() : requestedWorldName;
                    getServer().getGlobalRegionScheduler().execute(this, () -> {
                        World world = getServer().getWorld(worldName);
                        if (world == null) {
                            sendCommandMessage(sender, ChatColor.RED + "Unknown world: " + worldName);
                            return;
                        }
                        store.resetVisited(target.getUniqueId(), world.getUID());
                        String result = "Reset first-entry history for " + target.getName() + " in " + world.getName() + ".";
                        sendCommandMessage(sender, ChatColor.GREEN + result);
                    });
                }, () -> { });
            }
            default -> sender.sendMessage(ChatColor.RED + "Unknown subcommand. Use /ssk for help.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "info", "test", "setworld", "reset").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("test") || args[0].equalsIgnoreCase("reset"))) {
            List<String> names = new ArrayList<>();
            getServer().getOnlinePlayers().forEach(player -> names.add(player.getName()));
            return names.stream().filter(name -> name.toLowerCase(Locale.ROOT)
                    .startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("reset")) {
            return getServer().getWorlds().stream().map(World::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }
}
