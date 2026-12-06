package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.client.render.DroneRenderer;
import io.pengudev.opencomputers.common.entity.DroneEntity;

import net.minecraft.world.entity.MobCategory;

import com.tterrag.registrate.util.entry.EntityEntry;

public class OCEntities {

    public static final EntityEntry<DroneEntity> DRONE = OCRegistration.REGISTRATE
            .<DroneEntity>entity("drone", DroneEntity::new, MobCategory.MISC)
            .properties(builder -> builder.sized(12 / 16f, 6 / 16f)
                    .clientTrackingRange(5)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .fireImmune())
            .renderer(() -> DroneRenderer::new)
            .lang("Drone")
            .register();

    public static void init() {}
}
