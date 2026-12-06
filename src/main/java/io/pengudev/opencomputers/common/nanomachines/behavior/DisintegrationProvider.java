package io.pengudev.opencomputers.common.nanomachines.behavior;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.nanomachines.DisableReason;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.eventbus.api.Event;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Breaks the blocks around the player's feet and above, taking as long as the player would to mine each with what
 * they hold, with the cracks showing. The radius grows with active inputs. Blocks the player may not break, or that
 * would take over 30 seconds, are left alone; switching tools starts over. Deliberately has no name hint.
 */
public final class DisintegrationProvider extends AbstractProvider {

    public DisintegrationProvider() {
        super("c4e7e3c2-8069-4fbb-b08e-74b1bddcdfe7");
    }

    @Override
    public Iterable<Behavior> createBehaviors(Player player) {
        return List.of(new DisintegrationBehavior(player));
    }

    @Override
    protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
        return new DisintegrationBehavior(player);
    }

    private record Breaking(long started, long done, BlockState state, ItemStack tool, int breakerId, int[] stage) {}

    private static final class DisintegrationBehavior extends AbstractBehavior {

        private static final int SCAN_INTERVAL = 5;
        private static final int MAX_TICKS = 20 * 30;

        private final Map<BlockPos, Breaking> breaking = new HashMap<>();

        DisintegrationBehavior(Player player) {
            super(player);
        }

        @Override
        public void onDisable(DisableReason reason) {
            if (player.level() instanceof ServerLevel level) {
                breaking.forEach((pos, info) -> level.destroyBlockProgress(info.breakerId(), pos, -1));
            }
            breaking.clear();
        }

        @Override
        public void update() {
            if (!(player instanceof ServerPlayer serverPlayer) || player instanceof FakePlayer ||
                    !(player.level() instanceof ServerLevel level)) {
                return;
            }
            var controller = NanomachinesAPIImpl.INSTANCE.getController(player);
            int range = ConfigModules.get(NanomachinesConfig.class).disintegrationRange *
                    (controller == null ? 0 : controller.getInputCount(this));
            long now = level.getGameTime();
            BlockPos origin = player.blockPosition();

            Iterator<Map.Entry<BlockPos, Breaking>> entries = breaking.entrySet().iterator();
            while (entries.hasNext()) {
                Map.Entry<BlockPos, Breaking> entry = entries.next();
                BlockPos pos = entry.getKey();
                Breaking info = entry.getValue();
                if (!inRange(origin, pos, range) || !sameTool(info.tool(), player.getMainHandItem()) ||
                        level.getBlockState(pos) != info.state()) {
                    level.destroyBlockProgress(info.breakerId(), pos, -1);
                    entries.remove();
                } else if (now >= info.done()) {
                    level.destroyBlockProgress(info.breakerId(), pos, -1);
                    entries.remove();
                    serverPlayer.gameMode.destroyBlock(pos);
                } else {
                    int stage = (int) (10 * (now - info.started()) / Math.max(1, info.done() - info.started()));
                    if (stage != info.stage()[0]) {
                        info.stage()[0] = stage;
                        level.destroyBlockProgress(info.breakerId(), pos, stage);
                    }
                }
            }

            if (range <= 0 || (now + player.getId()) % SCAN_INTERVAL != 0) {
                return;
            }
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-range, 0, -range),
                    origin.offset(range, range * 2, range))) {
                if (!breaking.containsKey(pos)) {
                    tryStart(serverPlayer, level, pos.immutable(), now);
                }
            }
        }

        private static boolean inRange(BlockPos origin, BlockPos pos, int range) {
            int dy = pos.getY() - origin.getY();
            return Math.abs(pos.getX() - origin.getX()) <= range && Math.abs(pos.getZ() - origin.getZ()) <= range &&
                    dy >= 0 && dy <= range * 2;
        }

        private void tryStart(ServerPlayer player, ServerLevel level, BlockPos pos, long now) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !level.mayInteract(player, pos) ||
                    player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
                return;
            }
            float progress = state.getDestroyProgress(player, level, pos);
            if (progress <= 0) {
                return;
            }
            int ticks = (int) (1 / progress);
            if (ticks >= MAX_TICKS) {
                return;
            }
            var event = ForgeHooks.onLeftClickBlock(player, pos, Direction.UP,
                    ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
            if (event.isCanceled() || event.getUseBlock() == Event.Result.DENY ||
                    event.getUseItem() == Event.Result.DENY) {
                return;
            }
            int breakerId = 31 * player.getId() + pos.hashCode();
            breaking.put(pos, new Breaking(now, now + ticks, state, player.getMainHandItem().copy(), breakerId,
                    new int[] { 0 }));
            level.destroyBlockProgress(breakerId, pos, 0);
        }

        private static boolean sameTool(ItemStack before, ItemStack now) {
            if (before.isEmpty() || now.isEmpty()) {
                return before.isEmpty() && now.isEmpty();
            }
            return before.is(now.getItem()) && (now.isDamageableItem() || before.getDamageValue() ==
                    now.getDamageValue());
        }
    }
}
