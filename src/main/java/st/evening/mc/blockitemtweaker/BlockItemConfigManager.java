package st.evening.mc.blockitemtweaker;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class BlockItemConfigManager {
    private static final Logger logger = LogManager.getLogger(BlockItemTweakerConsts.MOD_ID + "-config");
    private static final JsonParser jsonParser = new JsonParser();

    private final Path configFile;
    private final BlockItemConfig config = new BlockItemConfig();
    @Nullable
    private BlockItemConfig syncedConfig = null;

    public BlockItemConfigManager(final Path configFile) {
        this.configFile = configFile;
    }

    public boolean load() {
        logger.info("Loading config from disk...");
        final JsonElement dto;
        try (final BufferedReader configIn = Files.newBufferedReader(configFile)) {
            dto = jsonParser.parse(configIn);
        } catch (final IOException e) {
            logger.error("Failed to read config file!", e);
            return false;
        }
        if (!dto.isJsonObject()) {
            logger.error("Config root must be a JSON object!");
            return false;
        }
        return config.load(logger, dto.getAsJsonObject());
    }

    public void sendSync(final SimpleNetworkWrapper net, final EntityPlayerMP player) {
        logger.info("Syncing config to client: {}", player.getName());
        net.sendTo(new S2CSyncBlockItemConfig(config), player);
    }

    public void broadcastSync(final SimpleNetworkWrapper net) {
        logger.info("Syncing config to all clients...");
        net.sendToAll(new S2CSyncBlockItemConfig(config));
    }

    public void receiveSync(final BlockItemConfig syncedConfig) {
        logger.info("Syncing config from server...");
        this.syncedConfig = syncedConfig;
    }

    public void clearSync() {
        logger.info("Resetting synced config...");
        syncedConfig = null;
    }

    public BlockItemConfig getConfig() {
        return syncedConfig != null ? syncedConfig : config;
    }
}
