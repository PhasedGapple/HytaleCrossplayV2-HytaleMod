package org.PhasedGapple.hytalecrossplay;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import org.joml.Vector3f;

public class Utilities {
    public static void Teleport(PlayerRef ref, double x, double y, double z)
    {
        World world                      = Universe.get().getWorld(ref.getWorldUuid());
        if (world                       == null) return;

        world.execute(() -> {
            Ref<EntityStore> reference   = ref.getReference();
            if (reference               == null) return;

            Store<EntityStore> store     = reference.getStore();
            TransformComponent transform = store.getComponent(reference, TransformComponent.getComponentType());
            float pitch                  = 0f;
            float yaw                    = 0f;

            if (transform               != null) {
                var rot                  = transform.getRotation();
                pitch                    = rot.x;
                yaw                      = rot.y;
            }

            Teleport teleport            = Teleport.createForPlayer(world, new Vector3d(x, y, z), new Rotation3f(pitch, yaw, 0f));
            store.addComponent(reference, Teleport.getComponentType(), teleport);
        });
    }
}
