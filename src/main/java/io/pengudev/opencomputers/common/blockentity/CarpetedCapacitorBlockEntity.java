package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

/**
 * A capacitor with a carpet on it: generates energy once a second while two or more sheep, or two or more cats
 * or cats, stand on it. Now and then one of them gets a shock for it.
 */
public class CarpetedCapacitorBlockEntity extends CapacitorBlockEntity {

    private static final int SHOCK_COOLDOWN = 20 * 60;

    private long nextShockTime;

    public CarpetedCapacitorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CARPETED_CAPACITOR.get(), pos, state);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Power,
                DeviceAttribute.Description, "Battery",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "CarpetedCapBank3x",
                DeviceAttribute.Capacity, String.valueOf(maxCapacity()));
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (!(node instanceof Connector connector) || (level.getGameTime() + hashCode()) % 20 != 0) {
            return;
        }
        PowerConfig config = ConfigModules.get(PowerConfig.class);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition.above()),
                LivingEntity::isAlive);
        double power = fromGroup(entities.stream().filter(e -> e instanceof Sheep).toList(), config.sheepPower,
                config.carpetDamageChance) +
                fromGroup(entities.stream().filter(e -> e instanceof Ocelot || e instanceof Cat).toList(),
                        config.catPower, config.carpetDamageChance);
        if (power > 0) {
            connector.changeBuffer(power);
        }
    }

    private double fromGroup(List<LivingEntity> group, double power, double shockChance) {
        if (group.size() < 2) {
            return 0;
        }
        if (shockChance > 0 && nextShockTime < level.getGameTime()) {
            for (LivingEntity entity : group) {
                if (level.random.nextDouble() < shockChance) {
                    entity.hurt(level.damageSources().generic(), 1);
                    entity.setLastHurtByMob(entity);
                    nextShockTime = level.getGameTime() + SHOCK_COOLDOWN;
                    break;
                }
            }
        }
        return power;
    }
}
