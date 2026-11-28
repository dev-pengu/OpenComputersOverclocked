package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.OwnPetVisibilityPacket;
import io.pengudev.opencomputers.common.network.packet.PetVisibilityPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Small robots floating next to the original OpenComputers team (and friends), as a thank you:
 * each in its own color, trailing behind its owner a little when they move and turn. Players can hide their own pet
 * for everyone with the {@code hideOwnPet} client option.
 */
public final class PetRenderer {

    private static final int LIGHT_COLOR = 0xF23030;

    private static final Map<UUID, Integer> ENTITLED = Map.ofEntries(
            entitled("9f1f262f-0d68-4e13-9161-9eeaf4a0a1a8", 0.3, 0.9, 0.6), // Sangar
            entitled("18f8bed4-f027-44af-8947-6a3a2317645a", 1.0, 0.0, 0.0), // Jodarion
            entitled("36123742-2cf6-4cfc-8b65-278581b3caeb", 0.5, 0.7, 1.0), // DaKaTotal
            entitled("2c0c214b-96f4-4565-b513-de90d5fbc977", 1.0, 0.0, 0.0), // MichiRavencroft
            entitled("f3ba6ec8-c280-4950-bb08-1fcb2eab3a9c", 0.18, 0.95, 0.922), // Vexatos
            entitled("9d636bdd-b9f4-4b80-b9ce-586ca04bd4f3", 0.8, 0.77, 0.75), // StoneNomad
            entitled("23c7ed71-fb13-4abe-abe7-f355e1de6e62", 0.3, 0.3, 1.0), // LizzyTheSiren
            entitled("076541f1-f10a-46de-a127-dfab8adfbb75", 0.2, 1.0, 0.1), // vifino
            entitled("e7e90198-0ccf-4662-a827-192ec8f4419d", 0.0, 0.2, 0.6), // Izaya
            entitled("f514ee69-7bbb-4e46-9e94-d8176324cec2", 0.098, 0.471, 0.784), // Wobbo
            entitled("f812c043-78ba-4324-82ae-e8f05c52ae6e", 0.1, 0.8, 0.5), // payonel
            entitled("391e507c-1694-45f3-87de-452a6b9f9b65", 0.0, 1.0, 0.4) // cmdrGentoo, author of this port
    );

    private static final Set<UUID> HIDDEN = ConcurrentHashMap.newKeySet();

    private static final Cache<Player, PetLocation> LOCATIONS = CacheBuilder.newBuilder()
            .weakKeys()
            .expireAfterAccess(5, TimeUnit.SECONDS)
            .build();

    private static boolean initialized;

    private PetRenderer() {}

    private static Map.Entry<UUID, Integer> entitled(String id, double r, double g, double b) {
        return Map.entry(UUID.fromString(id), (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255));
    }

    // ----------------------------------------------------------------------- //

    public static void onVisibility(PetVisibilityPacket packet) {
        Player self = Minecraft.getInstance().player;
        if (!initialized && self != null) {
            initialized = true;
            boolean visible = !ConfigModules.get(ClientConfig.class).hideOwnPet;
            if (!visible) {
                HIDDEN.add(self.getUUID());
            }
            NetworkService.sendToServer(new OwnPetVisibilityPacket(visible));
        }
        packet.visibility().forEach((id, visible) -> {
            if (visible) {
                HIDDEN.remove(id);
            } else {
                HIDDEN.add(id);
            }
        });
    }

    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn e) {
        initialized = false;
        HIDDEN.clear();
        LOCATIONS.invalidateAll();
    }

    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        LOCATIONS.cleanUp();
        LOCATIONS.asMap().values().forEach(PetLocation::update);
    }

    public static void onRenderPlayer(RenderPlayerEvent.Post e) {
        Player player = e.getEntity();
        Integer color = ENTITLED.get(player.getUUID());
        if (color == null || HIDDEN.contains(player.getUUID())) {
            return;
        }
        PetLocation location;
        try {
            location = LOCATIONS.get(player, () -> new PetLocation(player));
        } catch (ExecutionException ex) {
            return;
        }

        float partialTick = e.getPartialTick();
        long time = player.level().getGameTime();
        int jitter = player.hashCode() ^ 0xFF;
        float hover = (float) (Math.sin(jitter + (time + partialTick) / 20.0) * 0.03);

        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(0, 1.62 - (player.isCrouching() ? 0.125 : 0), 0);
        location.applyInterpolatedTransformations(pose, partialTick);
        pose.scale(0.3f, 0.3f, 0.3f);
        pose.translate(0, hover, 0);
        RobotRenderer.renderChassis(pose, e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY,
                true, LIGHT_COLOR, jitter + time / 20.0, color);
        pose.popPose();
    }

    // ----------------------------------------------------------------------- //

    private static final class PetLocation {

        private final Player owner;
        private double x, y, z;
        private float yaw;
        private double lastX, lastY, lastZ;
        private float lastYaw;

        PetLocation(Player owner) {
            this.owner = owner;
            yaw = lastYaw = owner.getYRot();
        }

        void update() {
            lastX = x;
            lastY = y;
            lastZ = z;
            lastYaw = yaw;
            x = (x + owner.xo - owner.getX()) * 0.05;
            y = (y + owner.yo - owner.getY()) * 0.05;
            z = (z + owner.zo - owner.getZ()) * 0.05;
            yaw += (owner.getYRot() - yaw) * 0.2f;
        }

        void applyInterpolatedTransformations(PoseStack pose, float partialTick) {
            pose.translate(Mth.lerp(partialTick, lastX, x), Mth.lerp(partialTick, lastY, y),
                    Mth.lerp(partialTick, lastZ, z));
            float rotation = isForInventory() ? owner.getYRot() : Mth.lerp(partialTick, lastYaw, yaw);
            pose.mulPose(Axis.YP.rotationDegrees(-rotation));
            pose.translate(0.3, -0.1, -0.2);
        }

        private boolean isForInventory() {
            Minecraft mc = Minecraft.getInstance();
            return mc.screen != null && owner == mc.player;
        }
    }
}
