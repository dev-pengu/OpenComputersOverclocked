package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.AnalyzePacket;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The analyzer: shows the address, component name, energy and, for computers, errors, components and users of what
 * it's used on. On a screen's front, sneaking copies the line under it, and using it pastes that line.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class AnalyzerItem extends Item {

    public static final String TAG_CLIPBOARD = "oc:clipboard";

    private static final String PREFIX = "gui." + Constants.MOD_ID + ".analyzer.";
    public static final String ADDRESS = PREFIX + "address";
    public static final String ADDRESS_COPIED = PREFIX + "address_copied";
    public static final String COMPONENT_NAME = PREFIX + "component_name";
    public static final String COMPONENTS = PREFIX + "components";
    public static final String COPY_TO_CLIPBOARD = PREFIX + "copy_to_clipboard";
    public static final String LAST_ERROR = PREFIX + "last_error";
    public static final String STORED_ENERGY = PREFIX + "stored_energy";
    public static final String TOTAL_ENERGY = PREFIX + "total_energy";
    public static final String USERS = PREFIX + "users";
    public static final String WIRELESS_STRENGTH = PREFIX + "wireless_strength";
    public static final String ROBOT_NAME = PREFIX + "robot_name";
    public static final String ROBOT_OWNER = PREFIX + "robot_owner";
    public static final String ROBOT_XP = PREFIX + "robot_xp";

    public static final String[][] ENGLISH = {
            { ADDRESS, "Address: %s" },
            { ADDRESS_COPIED, "Address copied to clipboard." },
            { COMPONENT_NAME, "Component name: %s" },
            { COMPONENTS, "Number of connected components: %s" },
            { COPY_TO_CLIPBOARD, "Click to copy to clipboard." },
            { LAST_ERROR, "Last error: %s" },
            { STORED_ENERGY, "Stored energy: %s" },
            { TOTAL_ENERGY, "Total stored energy: %s" },
            { USERS, "Users: %s" },
            { WIRELESS_STRENGTH, "Signal strength: %s" },
            { ROBOT_NAME, "Name: %s" },
            { ROBOT_OWNER, "Owner: %s" },
            { ROBOT_XP, "Experience: %s (Level %s)" },
            { "gui.Error.ComponentOverflow", "Too many components connected to the computer." },
            { "gui.Error.InternalError", "Internal error, please see the log file. This is probably a bug." },
            { "gui.Error.NoCPU", "No CPU is installed in the computer." },
            { "gui.Error.NoEnergy", "Not enough energy." },
            { "gui.Error.NoRAM", "No RAM is installed in the computer." },
            { "gui.Error.OutOfMemory", "Out of memory." },
    };

    public AnalyzerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Sneak-using it in the air forgets the copied line. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.getTag() != null && stack.getTag().contains(TAG_CLIPBOARD)) {
            if (!level.isClientSide()) {
                stack.removeTagKey(TAG_CLIPBOARD);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }

    /** First, so it analyzes blocks instead of using them. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        BlockEntity blockEntity = level.getBlockEntity(context.getClickedPos());
        if (blockEntity instanceof ScreenBlockEntity screen &&
                context.getClickedFace() == screen.getBlockState().getValue(ScreenBlock.FACING)) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide()) {
                    copyLine(stack, screen, context);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains(TAG_CLIPBOARD)) {
                if (!level.isClientSide()) {
                    screen.origin().buffer().clipboard(tag.getString(TAG_CLIPBOARD), player);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        Node[] nodes = nodes(blockEntity, stack, context);
        if (nodes == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            analyze(nodes, serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static Node @Nullable [] nodes(@Nullable Object thing, ItemStack stack, @Nullable UseOnContext context) {
        if (thing instanceof Analyzable analyzable) {
            return analyzable.onAnalyze(stack, context);
        }
        if (thing instanceof SidedEnvironment sided) {
            return new Node[] { context == null ? null : sided.sidedNode(context.getClickedFace()) };
        }
        if (thing instanceof Environment environment) {
            return new Node[] { environment.node() };
        }
        return null;
    }

    /** Analyzes entities, like drones and robots, once there are some. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        ItemStack stack = e.getItemStack();
        if (!stack.is(OCItems.ANALYZER.get())) {
            return;
        }
        Node[] nodes = nodes(e.getTarget(), stack, null);
        if (nodes != null) {
            if (e.getEntity() instanceof ServerPlayer player) {
                analyze(nodes, player);
            }
            e.getEntity().swing(e.getHand());
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Copies the line of the screen that was clicked into the analyzer, or forgets it if it's empty. */
    private static void copyLine(ItemStack stack, ScreenBlockEntity screen, UseOnContext context) {
        stack.removeTagKey(TAG_CLIPBOARD);
        double[] position = ScreenBlock.bufferPosition(screen, context.getClickLocation());
        if (position == null) {
            return;
        }
        ScreenTextBuffer buffer = screen.origin().buffer();
        String line;
        synchronized (buffer) {
            int row = (int) position[1];
            line = row >= 0 && row < buffer.getViewportHeight() ? buffer.data().lineToString(row) : "";
        }
        if (!line.isBlank()) {
            stack.getOrCreateTag().putString(TAG_CLIPBOARD, line);
        }
    }

    private static void analyze(Node[] nodes, ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        for (Node node : nodes) {
            if (node == null) {
                continue;
            }
            if (node.host() instanceof Machine machine) {
                if (machine.lastError() != null) {
                    player.sendSystemMessage(line(LAST_ERROR,
                            net.minecraft.network.chat.Component.translatable(machine.lastError())));
                }
                player.sendSystemMessage(line(COMPONENTS, machine.componentCount() + "/" + machine.maxComponents()));
                String[] users = machine.users();
                if (users.length > 0) {
                    player.sendSystemMessage(line(USERS, String.join(", ", users)));
                }
            }
            if (node instanceof Connector connector) {
                if (connector.localBufferSize() > 0) {
                    player.sendSystemMessage(line(STORED_ENERGY,
                            energy(connector.localBuffer(), connector.localBufferSize())));
                }
                player.sendSystemMessage(line(TOTAL_ENERGY,
                        energy(connector.globalBuffer(), connector.globalBufferSize())));
            }
            if (node instanceof Component component) {
                player.sendSystemMessage(line(COMPONENT_NAME, component.name()));
            }
            String address = node.address();
            if (address != null && !address.isEmpty()) {
                player.sendSystemMessage(line(ADDRESS, address).withStyle(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, address))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                net.minecraft.network.chat.Component.translatable(COPY_TO_CLIPBOARD)))));
                // Copied right away if the player holds control.
                NetworkService.sendToPlayer(player, new AnalyzePacket(address));
            }
        }
    }

    private static String energy(double value, double size) {
        return String.format(Locale.ROOT, "%.2f/%.2f", value, size);
    }

    public static MutableComponent line(String key, Object... values) {
        Object[] arguments = new Object[values.length];
        for (int i = 0; i < values.length; i++) {
            arguments[i] = values[i] instanceof net.minecraft.network.chat.Component component ?
                    component.copy().withStyle(ChatFormatting.WHITE) :
                    net.minecraft.network.chat.Component.literal(String.valueOf(values[i]))
                            .withStyle(ChatFormatting.WHITE);
        }
        return net.minecraft.network.chat.Component.translatable(key, arguments).withStyle(ChatFormatting.GOLD);
    }
}
