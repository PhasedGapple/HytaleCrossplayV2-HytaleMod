package org.PhasedGapple.hytalecrossplay;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.xml.crypto.dsig.Transform;

public class PlayerMovements extends EntityTickingSystem<EntityStore> {
    private static final Query<EntityStore> QUERY = Query.and(Player.getComponentType(), PlayerRef.getComponentType(), TransformComponent.getComponentType());
    private final TCPClient tcpClient;
    private long lastUpdate = 0;

    public PlayerMovements(TCPClient tcpClient) {
        this.tcpClient = tcpClient;
    }

    @Override
    public void tick(float dk, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());

        long now = System.currentTimeMillis();

        if (now - lastUpdate < 75) return;

        lastUpdate = now;

        if (transform      == null) return;

        var position        = transform.getPosition();
        var rotation        = transform.getRotation();

        double x            = position.x;
        double y            = position.y;
        double z            = position.z;

        float yaw           = (float) Math.toDegrees(rotation.y);
        float pitch         = (float) Math.toDegrees(rotation.x);

        PlayerRef playerRef = chunk.getComponent(index, PlayerRef.getComponentType());
        if     (playerRef  == null) return;

        MovementStatesComponent msc = chunk.getComponent(index, MovementStatesComponent.getComponentType());
        if (msc == null) return;

        MovementStates states = msc.getMovementStates();

        String username     = playerRef.getUsername();

        tcpClient.MoveEvent(username, x, y, z, yaw, pitch, states.crouching, states.sprinting);
    }

    @Nullable
    @Override
    public Query<EntityStore> getQuery() {
        return QUERY;
    }
}
