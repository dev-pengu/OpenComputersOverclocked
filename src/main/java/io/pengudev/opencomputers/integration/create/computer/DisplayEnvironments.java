package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlock;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity.ComputerSignal.TubeDisplay;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Create's nixie tubes and display links. */
final class DisplayEnvironments {

    private DisplayEnvironments() {}

    static final class NixieTube extends CreateEnvironment<NixieTubeBlockEntity> {

        NixieTube(NixieTubeBlockEntity blockEntity) {
            super(blockEntity, "create_nixie_tube");
        }

        @Override
        protected void onFirstAttach() {
            Level level = target.getLevel();
            if (level != null) {
                NixieTubeBlock.walkNixies(level, target.getBlockPos(), true, (pos, index) -> {
                    if (level.getBlockEntity(pos) instanceof NixieTubeBlockEntity tube) {
                        tube.displayEmptyText(index);
                    }
                });
            }
        }

        @Override
        protected void onLastDetach() {
            Level level = target.getLevel();
            if (level == null || !(level.getBlockState(target.getBlockPos()).getBlock() instanceof NixieTubeBlock)) {
                return;
            }
            NixieTubeBlock.walkNixies(level, target.getBlockPos(), false, (pos, index) -> {
                if (level.getBlockEntity(pos) instanceof NixieTubeBlockEntity tube) {
                    NixieTubeBlock.updateDisplayedRedstoneValue(tube, true);
                }
            });
        }

        @Callback(doc = "function(text:string[, color:string]) -- Show text on the row of tubes, optionally in a " +
                "dye color (e.g. \"light_blue\").")
        public Object[] setText(Context context, Arguments args) {
            String text = args.checkString(0);
            DyeColor color = args.count() > 1 && args.optString(1, null) != null ? color(args.checkString(1)) :
                    null;
            if (target.getLevel() != null) {
                target.computerSignal = null;
                change(Component.Serializer.toJson(Component.literal(text)), color);
            }
            return null;
        }

        @Callback(doc = "function(color:string) -- Set the dye color of the row's text (e.g. \"light_blue\").")
        public Object[] setTextColor(Context context, Arguments args) {
            DyeColor color = color(args.checkString(0));
            if (target.getLevel() != null) {
                change(null, color);
            }
            return null;
        }

        @Callback(doc = "function(color:string) -- Same as setTextColor.")
        public Object[] setTextColour(Context context, Arguments args) {
            return setTextColor(context, args);
        }

        private static DyeColor color(String name) {
            DyeColor color = DyeColor.byName(name.equals("grey") ? "gray" : name, null);
            if (color == null) {
                throw new IllegalArgumentException(ErrorMessage.UNKNOWN_COLOR.formatted(name));
            }
            return color;
        }

        private void change(String json, DyeColor color) {
            Level level = target.getLevel();
            BlockState state = level.getBlockState(target.getBlockPos());
            NixieTubeBlock.walkNixies(level, target.getBlockPos(), true, (pos, index) -> {
                if (json != null && level.getBlockEntity(pos) instanceof NixieTubeBlockEntity tube) {
                    tube.displayCustomText(json, index);
                }
                if (color != null) {
                    level.setBlockAndUpdate(pos, NixieTubeBlock.withColor(state, color));
                }
            });
        }

        @Callback(doc = "function(first:table[, second:table]) -- Show the tube as a signal light: fields r, g, b " +
                "(0-255), glowWidth, glowHeight (1-4), blinkPeriod and blinkOffTime (0-255 ticks), per tube half.")
        public Object[] setSignal(Context context, Arguments args) {
            if (args.isTable(0)) {
                setSignal(signal().first, Tables.normalize(args.checkTable(0)));
            }
            if (args.count() > 1 && args.isTable(1)) {
                setSignal(signal().second, Tables.normalize(args.checkTable(1)));
            }
            return null;
        }

        private NixieTubeBlockEntity.ComputerSignal signal() {
            if (target.computerSignal == null) {
                target.computerSignal = new NixieTubeBlockEntity.ComputerSignal();
            }
            return target.computerSignal;
        }

        private void setSignal(TubeDisplay display, Map<?, ?> attributes) {
            if (attributes.containsKey("r")) display.r = constrain("r", 0, 255, attributes.get("r"));
            if (attributes.containsKey("g")) display.g = constrain("g", 0, 255, attributes.get("g"));
            if (attributes.containsKey("b")) display.b = constrain("b", 0, 255, attributes.get("b"));
            if (attributes.containsKey("glowWidth")) {
                display.glowWidth = constrain("glowWidth", 1, 4, attributes.get("glowWidth"));
            }
            if (attributes.containsKey("glowHeight")) {
                display.glowHeight = constrain("glowHeight", 1, 4, attributes.get("glowHeight"));
            }
            if (attributes.containsKey("blinkPeriod")) {
                display.blinkPeriod = constrain("blinkPeriod", 0, 255, attributes.get("blinkPeriod"));
            }
            if (attributes.containsKey("blinkOffTime")) {
                display.blinkOffTime = constrain("blinkOffTime", 0, 255, attributes.get("blinkOffTime"));
            }
            if (display.r == 0 && display.g == 0 && display.b == 0) {
                display.blinkPeriod = 0;
                display.blinkOffTime = 0;
            } else if (display.blinkPeriod == 0) {
                display.blinkPeriod = 1;
                display.blinkOffTime = 0;
            }
            target.notifyUpdate();
        }

        private static byte constrain(String name, int min, int max, Object value) {
            if (!(value instanceof Number number)) {
                throw new IllegalArgumentException(ErrorMessage.BAD_NUMBER_FIELD.formatted(name));
            }
            int n = number.intValue();
            if (n < min || n > max) {
                throw new IllegalArgumentException(ErrorMessage.FIELD_OUT_OF_RANGE.formatted(name, min, max));
            }
            return (byte) n;
        }
    }

    static final class DisplayLink extends CreateEnvironment<DisplayLinkBlockEntity> {

        private static final String LINES = "ComputerSourceList";

        private int cursorX;
        private int cursorY;

        DisplayLink(DisplayLinkBlockEntity blockEntity) {
            super(blockEntity, "create_display_link");
        }

        @Callback(direct = true, doc = "function(x:number, y:number) -- Move the cursor.")
        public synchronized Object[] setCursorPos(Context context, Arguments args) {
            cursorX = args.checkInteger(0) - 1;
            cursorY = args.checkInteger(1) - 1;
            return null;
        }

        @Callback(direct = true, doc = "function():number, number -- Get the cursor position.")
        public synchronized Object[] getCursorPos(Context context, Arguments args) {
            return new Object[] { cursorX + 1, cursorY + 1 };
        }

        @Callback(doc = "function():number, number -- Get the size of the target, in rows and columns.")
        public Object[] getSize(Context context, Arguments args) {
            target.updateGatheredData();
            if (target.activeTarget == null) {
                return new Object[] { 0, 0 };
            }
            DisplayTargetStats stats = target.activeTarget.provideStats(new DisplayLinkContext(target.getLevel(),
                    target));
            return new Object[] { stats.maxRows(), stats.maxColumns() };
        }

        @Callback(direct = true, doc = "function():boolean -- Whether the target shows colors (it doesn't).")
        public Object[] isColor(Context context, Arguments args) {
            return new Object[] { false };
        }

        @Callback(direct = true, doc = "function():boolean -- Same as isColor.")
        public Object[] isColour(Context context, Arguments args) {
            return new Object[] { false };
        }

        @Callback(direct = true, doc = "function(text:string) -- Write text at the cursor, moving it to its end.")
        public Object[] write(Context context, Arguments args) {
            write(args.checkString(0));
            return null;
        }

        @Callback(direct = true, doc = "function(bytes:string or table) -- Write UTF-8 bytes at the cursor.")
        public Object[] writeBytes(Context context, Arguments args) {
            byte[] bytes;
            if (args.isTable(0)) {
                List<Object> values = Tables.asList(Tables.normalize(args.checkTable(0)));
                if (values == null) {
                    throw new IllegalArgumentException(ErrorMessage.BAD_BYTE_LIST);
                }
                bytes = new byte[values.size()];
                for (int i = 0; i < bytes.length; i++) {
                    bytes[i] = values.get(i) instanceof Number n ? (byte) (n.intValue() & 0xFF) : 0;
                }
            } else {
                bytes = args.checkByteArray(0);
            }
            write(new String(bytes, StandardCharsets.UTF_8));
            return null;
        }

        private void write(String text) {
            synchronized (target) {
                ListTag lines = target.getSourceConfig().getList(LINES, Tag.TAG_STRING);
                int x;
                int y;
                synchronized (this) {
                    x = Math.max(0, cursorX);
                    y = Math.max(0, cursorY);
                    cursorX = x + text.length();
                }
                for (int i = lines.size(); i <= y; i++) {
                    lines.add(StringTag.valueOf(""));
                }
                StringBuilder line = new StringBuilder(lines.getString(y));
                line.append(" ".repeat(Math.max(0, x - line.length())));
                line.replace(x, Math.min(line.length(), x + text.length()), text);
                lines.set(y, StringTag.valueOf(line.toString()));
                target.getSourceConfig().put(LINES, lines);
            }
        }

        @Callback(direct = true, doc = "function() -- Clear the cursor's line.")
        public Object[] clearLine(Context context, Arguments args) {
            synchronized (target) {
                ListTag lines = target.getSourceConfig().getList(LINES, Tag.TAG_STRING);
                int y;
                synchronized (this) {
                    y = cursorY;
                }
                if (y >= 0 && y < lines.size()) {
                    lines.set(y, StringTag.valueOf(""));
                }
                target.getSourceConfig().put(LINES, lines);
            }
            return null;
        }

        @Callback(direct = true, doc = "function() -- Clear all lines.")
        public Object[] clear(Context context, Arguments args) {
            synchronized (target) {
                target.getSourceConfig().put(LINES, new ListTag());
            }
            return null;
        }

        @Callback(doc = "function() -- Send the written text to the target.")
        public Object[] update(Context context, Arguments args) {
            target.tickSource();
            return null;
        }
    }
}
