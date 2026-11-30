package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.component.BundledRedstoneCard;
import io.pengudev.opencomputers.server.component.RedstoneCard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RedstoneIOBlockEntity extends BlockEntityEnvironment implements RedstoneAware, RedstoneSides.Holder {

    private static final String TAG_REDSTONE = "oc:redstone";

    private final RedstoneCard component;
    private final RedstoneSides redstone;

    public RedstoneIOBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.REDSTONE_IO.get(), pos, state);
        component = BundledRedstone.isAvailable() ? new BundledRedstoneCard(this, true) : new RedstoneCard(this, true);
        node = component.node();
        redstone = new RedstoneSides(this, component::onRedstoneChanged);
        redstone.setOutputEnabled(true);
    }

    @Override
    public void serverTick() {
        super.serverTick();
        redstone.tick();
    }

    public void checkRedstoneInputChanged() {
        redstone.checkInputChanged();
    }

    @Override
    public RedstoneSides redstone() {
        return redstone;
    }

    public int emittedSignal(Direction side) {
        return redstone.emittedSignal(side);
    }

    // ----------------------------------------------------------------------- //
    // RedstoneAware

    @Override
    public int getInput(Direction side) {
        return redstone.getInput(side);
    }

    @Override
    public int getOutput(Direction side) {
        return redstone.getOutput(side);
    }

    @Override
    public boolean setOutput(Direction side, int value) {
        return redstone.setOutput(side, value);
    }

    @Override
    public int getBundledInput(Direction side, int color) {
        return redstone.getBundledInput(side, color);
    }

    @Override
    public int getBundledOutput(Direction side, int color) {
        return redstone.getBundledOutput(side, color);
    }

    @Override
    public boolean setBundledOutput(Direction side, int[] values) {
        return redstone.setBundledOutput(side, values);
    }

    @Override
    public BlockPos redstonePosition() {
        return worldPosition;
    }

    @Override
    public Direction toGlobal(Direction side) {
        return side;
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost

    @Override
    public Level level() {
        return level;
    }

    @Override
    public double xPosition() {
        return worldPosition.getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return worldPosition.getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return worldPosition.getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        if (level != null && level.getServer() != null) {
            level.getServer().execute(this::setChanged);
        }
    }

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        component.load(tag.getCompound(TAG_REDSTONE));
        redstone.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag componentTag = new CompoundTag();
        component.save(componentTag);
        tag.put(TAG_REDSTONE, componentTag);
        redstone.save(tag);
    }
}
