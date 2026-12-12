package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.server.debug.DebugCardAccess;
import io.pengudev.opencomputers.util.TypedNbt;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** The values of the debug card, for players and worlds. */
public final class DebugValues {

    private DebugValues() {}

    public static class PlayerValue extends AbstractValue {

        private String name;
        private @Nullable DebugCardAccess.Context access;

        public PlayerValue() {
            this("", null);
        }

        public PlayerValue(String name, @Nullable DebugCardAccess.Context access) {
            this.name = name;
            this.access = access;
        }

        private interface PlayerFunction {

            Object[] apply(ServerPlayer player) throws Exception;
        }

        private Object[] withPlayer(PlayerFunction f) throws Exception {
            DebugCard.checkAccess(access);
            ServerPlayer player = DebugCard.server().getPlayerList().getPlayerByName(name);
            return player == null ? new Object[] { null, "player is offline" } : f.apply(player);
        }

        @Callback(doc = "function():userdata -- Get the player's world object.")
        public Object[] getWorld(Context context, Arguments args) throws Exception {
            return withPlayer(player -> new Object[] { new WorldValue(player.serverLevel(), access) });
        }

        @Callback(doc = "function():string -- Get the player's game type.")
        public Object[] getGameType(Context context, Arguments args) throws Exception {
            return withPlayer(player -> new Object[] { player.gameMode.getGameModeForPlayer().getName() });
        }

        @Callback(doc = "function(gametype:string) -- Set the player's game type (survival, creative, adventure, spectator).")
        public Object[] setGameType(Context context, Arguments args) throws Exception {
            return withPlayer(player -> {
                player.setGameMode(GameType.byName(args.checkString(0), GameType.SURVIVAL));
                return null;
            });
        }

        @Callback(doc = "function():number, number, number -- Get the player's position.")
        public Object[] getPosition(Context context, Arguments args) throws Exception {
            return withPlayer(player -> new Object[] { player.getX(), player.getY(), player.getZ() });
        }

        @Callback(doc = "function(x:number, y:number, z:number) -- Set the player's position.")
        public Object[] setPosition(Context context, Arguments args) throws Exception {
            return withPlayer(player -> {
                player.teleportTo(args.checkDouble(0), args.checkDouble(1), args.checkDouble(2));
                return null;
            });
        }

        @Callback(doc = "function():number -- Get the player's health.")
        public Object[] getHealth(Context context, Arguments args) throws Exception {
            return withPlayer(player -> new Object[] { player.getHealth() });
        }

        @Callback(doc = "function():number -- Get the player's max health.")
        public Object[] getMaxHealth(Context context, Arguments args) throws Exception {
            return withPlayer(player -> new Object[] { player.getMaxHealth() });
        }

        @Callback(doc = "function(health:number) -- Set the player's health.")
        public Object[] setHealth(Context context, Arguments args) throws Exception {
            return withPlayer(player -> {
                player.setHealth((float) args.checkDouble(0));
                return null;
            });
        }

        @Override
        public void load(CompoundTag nbt) {
            super.load(nbt);
            access = DebugCard.loadAccess(nbt);
            name = nbt.getString("name");
        }

        @Override
        public void save(CompoundTag nbt) {
            super.save(nbt);
            DebugCard.saveAccess(access, nbt);
            nbt.putString("name", name);
        }
    }

    public static class WorldValue extends AbstractValue {

        private @Nullable ServerLevel level;
        private @Nullable DebugCardAccess.Context access;

        public WorldValue() {}

        public WorldValue(ServerLevel level, @Nullable DebugCardAccess.Context access) {
            this.level = level;
            this.access = access;
        }

        private ServerLevel level() throws Exception {
            DebugCard.checkAccess(access);
            if (level == null) {
                throw new Exception("world is not loaded");
            }
            return level;
        }

        private static BlockPos pos(Arguments args, int index) {
            return BlockPos.containing(args.checkDouble(index), args.checkDouble(index + 1),
                    args.checkDouble(index + 2));
        }

        private static Direction side(Arguments args, int index) {
            int side = args.checkInteger(index);
            if (side < 0 || side > 5) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
            }
            return Direction.from3DDataValue(side);
        }

        @Callback(doc = "function():string -- Gets the id of the current dimension, e.g. minecraft:overworld.")
        public Object[] getDimensionId(Context context, Arguments args) throws Exception {
            return new Object[] { level().dimension().location().toString() };
        }

        @Callback(doc = "function():string -- Gets the name of the current dimension.")
        public Object[] getDimensionName(Context context, Arguments args) throws Exception {
            return new Object[] { level().dimension().location().getPath() };
        }

        @Callback(doc = "function():number -- Gets the seed of the world.")
        public Object[] getSeed(Context context, Arguments args) throws Exception {
            return new Object[] { level().getSeed() };
        }

        @Callback(doc = "function():boolean -- Returns whether it is currently raining.")
        public Object[] isRaining(Context context, Arguments args) throws Exception {
            return new Object[] { level().isRaining() };
        }

        @Callback(doc = "function(value:boolean) -- Sets whether it is currently raining.")
        public Object[] setRaining(Context context, Arguments args) throws Exception {
            ((ServerLevelData) level().getLevelData()).setRaining(args.checkBoolean(0));
            return null;
        }

        @Callback(doc = "function():boolean -- Returns whether it is currently thundering.")
        public Object[] isThundering(Context context, Arguments args) throws Exception {
            return new Object[] { level().isThundering() };
        }

        @Callback(doc = "function(value:boolean) -- Sets whether it is currently thundering.")
        public Object[] setThundering(Context context, Arguments args) throws Exception {
            ((ServerLevelData) level().getLevelData()).setThundering(args.checkBoolean(0));
            return null;
        }

        @Callback(doc = "function():number -- Get the current world time.")
        public Object[] getTime(Context context, Arguments args) throws Exception {
            return new Object[] { level().getDayTime() };
        }

        @Callback(doc = "function(value:number) -- Set the current world time.")
        public Object[] setTime(Context context, Arguments args) throws Exception {
            level().setDayTime((long) args.checkDouble(0));
            return null;
        }

        @Callback(doc = "function():number, number, number -- Get the current spawn point coordinates.")
        public Object[] getSpawnPoint(Context context, Arguments args) throws Exception {
            BlockPos spawn = level().getSharedSpawnPos();
            return new Object[] { spawn.getX(), spawn.getY(), spawn.getZ() };
        }

        @Callback(doc = "function(x:number, y:number, z:number) -- Set the spawn point coordinates.")
        public Object[] setSpawnPoint(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            level.setDefaultSpawnPos(new BlockPos(args.checkInteger(0), args.checkInteger(1), args.checkInteger(2)),
                    level.getSharedSpawnAngle());
            return null;
        }

        @Callback(doc = "function(x:number, y:number, z:number, sound:string, range:number) -- Play a sound at the specified coordinates.")
        public Object[] playSoundAt(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            ResourceLocation id = ResourceLocation.tryParse(args.checkString(3));
            if (id == null) {
                throw new IllegalArgumentException("invalid sound");
            }
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
            if (sound == null) {
                sound = SoundEvent.createVariableRangeEvent(id);
            }
            level.playSound(null, args.checkInteger(0), args.checkInteger(1), args.checkInteger(2), sound,
                    SoundSource.MASTER, args.checkInteger(4) / 15f + 0.5f, 1);
            return null;
        }

        // ------------------------------------------------------------------- //

        @Callback(doc = "function(x:number, y:number, z:number):string -- Get the name of the block at the specified coordinates.")
        public Object[] getBlockId(Context context, Arguments args) throws Exception {
            BlockState state = level().getBlockState(pos(args, 0));
            return new Object[] { String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())) };
        }

        @Callback(doc = "function(x:number, y:number, z:number):table -- Get the block state properties of the block at the specified coordinates.")
        public Object[] getMetadata(Context context, Arguments args) throws Exception {
            BlockState state = level().getBlockState(pos(args, 0));
            Map<String, String> properties = new HashMap<>();
            for (Property<?> property : state.getProperties()) {
                properties.put(property.getName(), valueName(state, property));
            }
            return new Object[] { properties };
        }

        private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
            return property.getName(state.getValue(property));
        }

        @Callback(doc = "function(x:number, y:number, z:number):boolean -- Check whether the block at the specified coordinates is loaded.")
        public Object[] isLoaded(Context context, Arguments args) throws Exception {
            return new Object[] { level().isLoaded(pos(args, 0)) };
        }

        @Callback(doc = "function(x:number, y:number, z:number):boolean -- Check whether the block at the specified coordinates has a tile entity.")
        public Object[] hasTileEntity(Context context, Arguments args) throws Exception {
            return new Object[] { level().getBlockState(pos(args, 0)).hasBlockEntity() };
        }

        @Callback(doc = "function(x:number, y:number, z:number):table -- Get the NBT of the block at the specified coordinates.")
        public Object[] getTileNBT(Context context, Arguments args) throws Exception {
            BlockEntity blockEntity = level().getBlockEntity(pos(args, 0));
            return blockEntity == null ? null :
                    new Object[] { TypedNbt.toTypedMap(blockEntity.saveWithFullMetadata()) };
        }

        @Callback(doc = "function(x:number, y:number, z:number, nbt:table):boolean -- Set the NBT of the block at the specified coordinates.")
        public Object[] setTileNBT(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            BlockPos pos = pos(args, 0);
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) {
                return new Object[] { null, "no tile entity" };
            }
            Tag tag = TypedNbt.fromTypedMap(args.checkTable(3));
            if (!(tag instanceof CompoundTag compound)) {
                return new Object[] { null, "nbt tag compound expected, got '" + tag.getType().getName() + "'" };
            }
            blockEntity.load(compound);
            blockEntity.setChanged();
            level.sendBlockUpdated(pos, blockEntity.getBlockState(), blockEntity.getBlockState(), Block.UPDATE_ALL);
            return new Object[] { true };
        }

        @Callback(doc = "function(x:number, y:number, z:number):number -- Get the light opacity of the block at the specified coordinates.")
        public Object[] getLightOpacity(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            BlockPos pos = pos(args, 0);
            return new Object[] { level.getBlockState(pos).getLightBlock(level, pos) };
        }

        @Callback(doc = "function(x:number, y:number, z:number):number -- Get the light value of the block at the specified coordinates.")
        public Object[] getLightValue(Context context, Arguments args) throws Exception {
            return new Object[] { level().getMaxLocalRawBrightness(pos(args, 0)) };
        }

        @Callback(doc = "function(x:number, y:number, z:number):boolean -- Get whether the block at the specified coordinates is directly under the sky.")
        public Object[] canSeeSky(Context context, Arguments args) throws Exception {
            return new Object[] { level().canSeeSky(pos(args, 0)) };
        }

        @Callback(doc = "function(x:number, y:number, z:number, block:string[, meta]):boolean -- Set the block at the specified coordinates. The block is a name with optional state, e.g. minecraft:oak_log[axis=x].")
        public Object[] setBlock(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            BlockState state = parseState(level, args.checkString(3));
            return new Object[] { level.setBlock(pos(args, 0), state, Block.UPDATE_ALL) };
        }

        @Callback(doc = "function(x1:number, y1:number, z1:number, x2:number, y2:number, z2:number, block:string[, meta]) -- Set all blocks in the area defined by the two corner points (x1, y1, z1) and (x2, y2, z2).")
        public Object[] setBlocks(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            BlockPos from = pos(args, 0);
            BlockPos to = pos(args, 3);
            BlockState state = parseState(level, args.checkString(6));
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
            return null;
        }

        private static BlockState parseState(ServerLevel level, String block) {
            try {
                return BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), block, false).blockState();
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                throw new IllegalArgumentException("invalid block: " + e.getMessage());
            }
        }

        // ------------------------------------------------------------------- //

        private @Nullable <T> T capability(ServerLevel level, BlockPos pos, Direction side,
                                           net.minecraftforge.common.capabilities.Capability<T> capability) {
            BlockEntity blockEntity = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
            return blockEntity == null ? null : blockEntity.getCapability(capability, side).resolve().orElse(null);
        }

        @Callback(doc = "function(id:string, count:number, damage:number, nbt:string, x:number, y:number, z:number, side:number):boolean -- Insert an item stack into the inventory at the specified location. The NBT tag is expected in SNBT format.")
        public Object[] insertItem(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            ResourceLocation id = ResourceLocation.tryParse(args.checkString(0));
            if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) {
                throw new IllegalArgumentException("invalid item id");
            }
            Item item = ForgeRegistries.ITEMS.getValue(id);
            ItemStack stack = new ItemStack(item, args.checkInteger(1));
            String nbt = args.optString(3, "");
            if (!nbt.isEmpty()) {
                stack.setTag(TagParser.parseTag(nbt));
            }
            int damage = args.checkInteger(2);
            if (damage > 0) {
                stack.setDamageValue(damage);
            }
            IItemHandler inventory = capability(level, pos(args, 4), side(args, 7), ForgeCapabilities.ITEM_HANDLER);
            if (inventory == null) {
                return new Object[] { null, ErrorMessage.NO_INVENTORY };
            }
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
            return new Object[] { remainder.getCount() < stack.getCount() };
        }

        @Callback(doc = "function(x:number, y:number, z:number, slot:number[, count:number]):number -- Reduce the size of an item stack in the inventory at the specified location.")
        public Object[] removeItem(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            IItemHandler inventory = capability(level, pos(args, 0), null, ForgeCapabilities.ITEM_HANDLER);
            if (inventory == null) {
                return new Object[] { null, ErrorMessage.NO_INVENTORY };
            }
            int slot = args.checkInteger(3) - 1;
            if (slot < 0 || slot >= inventory.getSlots()) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
            }
            int count = args.optInteger(4, inventory.getSlotLimit(slot));
            return new Object[] { inventory.extractItem(slot, count, false).getCount() };
        }

        @Callback(doc = "function(id:string, amount:number, x:number, y:number, z:number, side:number):number -- Insert some fluid into the tank at the specified location.")
        public Object[] insertFluid(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            ResourceLocation id = ResourceLocation.tryParse(args.checkString(0));
            Fluid fluid = id == null ? null : ForgeRegistries.FLUIDS.getValue(id);
            if (fluid == null || fluid == Fluids.EMPTY) {
                throw new IllegalArgumentException("invalid fluid id");
            }
            IFluidHandler tank = capability(level, pos(args, 2), side(args, 5), ForgeCapabilities.FLUID_HANDLER);
            if (tank == null) {
                return new Object[] { null, ErrorMessage.NO_TANK };
            }
            return new Object[] { tank.fill(new FluidStack(fluid, args.checkInteger(1)),
                    IFluidHandler.FluidAction.EXECUTE) };
        }

        @Callback(doc = "function(amount:number, x:number, y:number, z:number, side:number):number -- Remove some fluid from a tank at the specified location.")
        public Object[] removeFluid(Context context, Arguments args) throws Exception {
            ServerLevel level = level();
            IFluidHandler tank = capability(level, pos(args, 1), side(args, 4), ForgeCapabilities.FLUID_HANDLER);
            if (tank == null) {
                return new Object[] { null, ErrorMessage.NO_TANK };
            }
            return new Object[] { tank.drain(args.checkInteger(0), IFluidHandler.FluidAction.EXECUTE).getAmount() };
        }

        // ------------------------------------------------------------------- //

        @Override
        public void load(CompoundTag nbt) {
            super.load(nbt);
            access = DebugCard.loadAccess(nbt);
            ResourceLocation id = ResourceLocation.tryParse(nbt.getString("dimension"));
            var server = io.pengudev.opencomputers.OpenComputers.getMinecraftServer();
            level = id == null || server == null ? null :
                    server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        }

        @Override
        public void save(CompoundTag nbt) {
            super.save(nbt);
            DebugCard.saveAccess(access, nbt);
            if (level != null) {
                nbt.putString("dimension", level.dimension().location().toString());
            }
        }
    }
}
