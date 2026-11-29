package io.pengudev.opencomputers.integration.probe;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.block.ChargerBlock;
import io.pengudev.opencomputers.common.blockentity.AssemblerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ChargerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.template.ComputerTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the mod's blocks show in probe overlays (Jade, The One Probe):
 * the address, stored energy and component name of the node on the side looked at, and what some blocks are
 * doing. Gathered on the server; each overlay's plugin only lays the lines out.
 * <p>
 * The nodes are the ones the analyzer reports for the side, see {@link Analyzable}, so racks show the server (or
 * other mountable) in the slot looked at.
 */
public final class BlockProbe {

    private BlockProbe() {}

    private static final String PREFIX = "probe." + Constants.MOD_ID + ".";
    public static final String BUILDING = PREFIX + "building";
    public static final String RACK_SLOT = PREFIX + "rack_slot";

    public static final String[][] ENGLISH = {
            { BUILDING, "Building: %s" },
            { RACK_SLOT, "Slot %s: %s" },
    };

    public enum Kind {
        ADDRESS,
        ENERGY,
        COMPONENT_NAME,
        INFO
    }

    public record Line(Kind kind, net.minecraft.network.chat.Component text, float progress) {

        static Line text(Kind kind, net.minecraft.network.chat.Component text) {
            return new Line(kind, text, -1);
        }

        public boolean isProgress() {
            return progress >= 0;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", kind.name());
            tag.putString("text", net.minecraft.network.chat.Component.Serializer.toJson(text));
            tag.putFloat("progress", progress);
            return tag;
        }

        public static @Nullable Line load(CompoundTag tag) {
            net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.Serializer
                    .fromJson(tag.getString("text"));
            if (text == null) {
                return null;
            }
            Kind kind;
            try {
                kind = Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException e) {
                kind = Kind.INFO;
            }
            return new Line(kind, text, tag.getFloat("progress"));
        }
    }

    public static ListTag save(List<Line> lines) {
        ListTag list = new ListTag();
        lines.forEach(line -> list.add(line.save()));
        return list;
    }

    public static List<Line> load(ListTag list) {
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Line line = Line.load(list.getCompound(i));
            if (line != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    public static List<Line> lines(Level level, BlockPos pos, Direction side, Vec3 hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<Line> lines = new ArrayList<>();
        if (blockEntity == null) {
            return lines;
        }

        if (blockEntity instanceof AssemblerBlockEntity assembler && assembler.isAssembling()) {
            int seconds = assembler.timeRemaining();
            lines.add(new Line(Kind.INFO, net.minecraft.network.chat.Component.translatable(ComputerTemplate.PROGRESS,
                    String.format(Locale.ROOT, "%.1f", assembler.progress()),
                    String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)),
                    (float) (assembler.progress() / 100)));
            if (!assembler.output().isEmpty()) {
                lines.add(Line.text(Kind.INFO, translatable(BUILDING, assembler.output().getHoverName())));
            }
        }
        if (blockEntity instanceof ChargerBlockEntity charger) {
            lines.add(Line.text(Kind.INFO, translatable(ChargerBlock.CHARGE_SPEED,
                    Math.round(charger.chargeSpeed() * 100) + "%")));
        }
        if (blockEntity instanceof RelayBlockEntity relay && relay.isWirelessEnabled()) {
            lines.add(Line.text(Kind.INFO, translatable(AnalyzerItem.WIRELESS_STRENGTH,
                    String.format(Locale.ROOT, "%.0f", relay.strength()))));
        }
        if (blockEntity instanceof RackBlockEntity rack) {
            int slot = rack.slotAt(side, hit);
            ItemStack mountable = slot < 0 ? ItemStack.EMPTY : rack.getItem(slot);
            if (!mountable.isEmpty()) {
                lines.add(Line.text(Kind.INFO, translatable(RACK_SLOT, slot + 1, mountable.getHoverName())));
            }
        }

        for (Node node : nodes(level, pos, blockEntity, side, hit)) {
            addNode(lines, node);
        }
        if (blockEntity instanceof DiskDriveBlockEntity drive) {
            ManagedEnvironment medium = drive.component(0);
            if (medium != null) {
                addNode(lines, medium.node());
            }
        }
        return lines;
    }

    private static Node[] nodes(Level level, BlockPos pos, BlockEntity blockEntity, Direction side, Vec3 hit) {
        Object target = blockEntity instanceof ScreenBlockEntity screen ? screen.origin() : blockEntity;
        if (target instanceof Analyzable analyzable) {
            UseOnContext context = new UseOnContext(level, null, InteractionHand.MAIN_HAND, ItemStack.EMPTY,
                    new BlockHitResult(hit, side, pos, false)) {};
            Node[] nodes = analyzable.onAnalyze(ItemStack.EMPTY, context);
            return nodes == null ? new Node[0] : nodes;
        }
        if (target instanceof SidedEnvironment sided) {
            Node node = sided.sidedNode(side);
            if (node != null) {
                return new Node[] { node };
            }
        }
        if (target instanceof Environment environment) {
            return new Node[] { environment.node() };
        }
        return new Node[0];
    }

    private static void addNode(List<Line> lines, @Nullable Node node) {
        if (node == null || node.reachability() == Visibility.None) {
            return;
        }
        if (node.address() != null && !node.address().isEmpty()) {
            lines.add(Line.text(Kind.ADDRESS, translatable(AnalyzerItem.ADDRESS, node.address())));
        }
        if (node instanceof Connector connector && connector.localBufferSize() > 0) {
            lines.add(Line.text(Kind.ENERGY, translatable(AnalyzerItem.STORED_ENERGY,
                    (int) connector.localBuffer() + "/" + (int) connector.localBufferSize())));
        }
        if (node instanceof Component component && component.name() != null && !component.name().isEmpty()) {
            lines.add(Line.text(Kind.COMPONENT_NAME, translatable(AnalyzerItem.COMPONENT_NAME, component.name())));
        }
    }

    private static MutableComponent translatable(String key, Object... args) {
        return net.minecraft.network.chat.Component.translatable(key, args);
    }
}
