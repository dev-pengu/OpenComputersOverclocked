package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.SignChangeEvent;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Base of the {@code sign} component of sign I/O upgrades: reads and writes the text of signs. Of a sign's two
 * sides, the one facing the device. Writing is only allowed where a player could break the sign, and not on waxed
 * signs.
 */
public abstract class UpgradeSign extends ManagedEnvironment implements DeviceInfo {

    private static final int MAX_LINE_LENGTH = 15;

    protected final EnvironmentHost host;

    protected UpgradeSign(EnvironmentHost host) {
        this.host = host;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Sign upgrade",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Labelizer Deluxe");
    }

    protected BlockPos hostPos() {
        return BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
    }

    protected @Nullable SignBlockEntity findSign(Direction side) {
        Level level = host.level();
        if (level == null) {
            return null;
        }
        BlockPos pos = hostPos();
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            return sign;
        }
        return level.getBlockEntity(pos.relative(side)) instanceof SignBlockEntity sign ? sign : null;
    }

    private boolean isFacingFront(SignBlockEntity sign) {
        BlockState state = sign.getBlockState();
        if (!(state.getBlock() instanceof SignBlock block)) {
            return true;
        }
        Vec3 center = block.getSignHitboxCenterPosition(state);
        double dx = host.xPosition() - (sign.getBlockPos().getX() + center.x);
        double dz = host.zPosition() - (sign.getBlockPos().getZ() + center.z);
        float rotation = block.getYRotationDegrees(state);
        float direction = (float) (Mth.atan2(dz, dx) * (180 / Math.PI)) - 90;
        return Mth.degreesDifferenceAbs(rotation, direction) <= 90;
    }

    private static String join(SignText text) {
        List<String> lines = new ArrayList<>();
        for (Component line : text.getMessages(false)) {
            lines.add(line.getString());
        }
        return String.join("\n", lines);
    }

    protected Object[] getValue(@Nullable SignBlockEntity sign) {
        if (sign == null) {
            return new Object[] { null, ErrorMessage.NO_SIGN };
        }
        return new Object[] { join(sign.getText(isFacingFront(sign))) };
    }

    protected Object[] setValue(@Nullable SignBlockEntity sign, String text) {
        if (sign == null) {
            return new Object[] { null, ErrorMessage.NO_SIGN };
        }
        String[] lines = new String[4];
        String[] given = text.split("\\R", -1);
        for (int i = 0; i < 4; i++) {
            String line = i < given.length ? given[i] : "";
            lines[i] = line.length() > MAX_LINE_LENGTH ? line.substring(0, MAX_LINE_LENGTH) : line;
        }
        if (!canChangeSign(sign, lines)) {
            return new Object[] { null, ErrorMessage.NOT_ALLOWED };
        }
        boolean front = isFacingFront(sign);
        SignText signText = sign.getText(front);
        for (int i = 0; i < 4; i++) {
            signText = signText.setMessage(i, Component.literal(lines[i]));
        }
        sign.setText(signText, front);
        Level level = sign.getLevel();
        if (level != null) {
            level.sendBlockUpdated(sign.getBlockPos(), sign.getBlockState(), sign.getBlockState(), 3);
        }
        MinecraftForge.EVENT_BUS.post(new SignChangeEvent.Post(sign, lines));
        return new Object[] { join(sign.getText(front)) };
    }

    @Override
    public void onMessage(io.pengudev.opencomputers.api.network.Message message) {
        super.onMessage(message);
        io.pengudev.opencomputers.server.tablet.TabletUse use = io.pengudev.opencomputers.server.tablet.TabletUse
                .of(message);
        if (use != null && use.player().level().getBlockEntity(use.pos()) instanceof SignBlockEntity sign) {
            use.data().putString("signText", join(sign.getText(isFacingFront(sign))));
        }
    }

    private boolean canChangeSign(SignBlockEntity sign, String[] lines) {
        if (sign.isWaxed() || !(host.level() instanceof ServerLevel level)) {
            return false;
        }
        FakePlayer player = FakePlayerFactory.get(level,
                ConfigModules.get(IntegrationConfig.class).fakePlayerProfile());
        Vec3 position = new Vec3(host.xPosition(), host.yPosition(), host.zPosition());
        player.setPos(position);
        if (!level.mayInteract(player, sign.getBlockPos())) {
            return false;
        }
        BlockEvent.BreakEvent breakEvent = new BlockEvent.BreakEvent(level, sign.getBlockPos(), sign.getBlockState(),
                player);
        if (MinecraftForge.EVENT_BUS.post(breakEvent)) {
            return false;
        }
        return !MinecraftForge.EVENT_BUS.post(new SignChangeEvent.Pre(sign, lines));
    }
}
