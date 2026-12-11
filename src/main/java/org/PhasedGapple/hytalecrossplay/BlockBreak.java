package org.PhasedGapple.hytalecrossplay;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.BlockIdMatcher;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import java.util.Map;

import static org.PhasedGapple.hytalecrossplay.TCPClient.BLOCK_MAPPING;

public class BlockBreak extends EntityEventSystem<EntityStore, BreakBlockEvent> {
    TCPClient client;

    public BlockBreak(TCPClient client)
    {
        super(BreakBlockEvent.class);
        this.client = client;
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> Buffer, BreakBlockEvent event) {
        PlayerRef playerRef = chunk.getComponent(index, PlayerRef.getComponentType());

        if (playerRef == null) return;

        String username = playerRef.getUsername();
        Vector3i pos = event.getTargetBlock();

        client.PlaceBlockEvent(username, pos.x, pos.y, pos.z, "minecraft:air", "minecraft:overworld");
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
