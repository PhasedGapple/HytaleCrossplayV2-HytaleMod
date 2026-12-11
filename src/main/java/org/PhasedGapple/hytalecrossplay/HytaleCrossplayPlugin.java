package org.PhasedGapple.hytalecrossplay;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.event.EventRegistry;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.logger.HytaleLogger;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.logging.Level;

/**
 * HytaleCrossplay - A Hytale server plugin.
 *
 * @author PhasedGapple
 * @version 1.0.0
 */
public class HytaleCrossplayPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static HytaleCrossplayPlugin instance;
    TCPClient server;

    public HytaleCrossplayPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static HytaleCrossplayPlugin getInstance() {
        return instance;
    }

    @Override
    protected void setup() {
        String host = "127.0.0.1";
        int    port = 23474;

        String authkey = "W395iWoFb9VMR3";

        LOGGER.atInfo().log("[HytaleCrossplay] Connecting to TCP Server.");

        server = new TCPClient();
        try {
            server.connect(host, port, authkey, LOGGER);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        EventRegistry events = this.getEventRegistry();

        events.register(PlayerConnectEvent.class, event -> {
            String username = event.getPlayerRef().getUsername();
            Vector3d pos = event.getPlayerRef().getTransform().getPosition();

            server.JoinEvent(username, pos.x, pos.y, pos.z);
        });

        getEntityStoreRegistry().registerSystem(new BlockPlace(server));
        getEntityStoreRegistry().registerSystem(new BlockBreak(server));
        getEntityStoreRegistry().registerSystem(new PlayerMovements(server));
    }

    @Override
    protected void start() {
        LOGGER.at(Level.INFO).log("[HytaleCrossplay] Started!");
    }

    @Override
    protected void shutdown() {
        LOGGER.at(Level.INFO).log("[HytaleCrossplay] Shutting down...");
        instance = null;
    }
}