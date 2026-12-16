package xyz.duckycash.ssk;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Logger;

final class PlayerWorldStore {
    private final File file;
    private final Logger logger;
    private final YamlConfiguration data;

    PlayerWorldStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
        if (!file.getParentFile().exists() && !file.getParentFile().mkdirs()) {
            logger.warning("Could not create SSK data directory.");
        }
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    synchronized boolean hasVisited(UUID playerId, UUID worldId) {
        return data.getBoolean("players." + playerId + "." + worldId, false);
    }

    synchronized void markVisited(UUID playerId, UUID worldId) {
        data.set("players." + playerId + "." + worldId, true);
        save();
    }

    synchronized void resetVisited(UUID playerId, UUID worldId) {
        data.set("players." + playerId + "." + worldId, null);
        save();
    }

    synchronized void save() {
        try {
            data.save(file);
        } catch (IOException exception) {
            logger.severe("Could not save player first-entry data: " + exception.getMessage());
        }
    }
}
