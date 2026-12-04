package io.pengudev.opencomputers.integration.create.computer;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.network.PacketDistributor;

import com.simibubi.create.AllPackets;
import com.simibubi.create.compat.computercraft.AbstractComputerBehaviour;
import com.simibubi.create.compat.computercraft.AttachedComputerPacket;
import com.simibubi.create.compat.computercraft.events.ComputerEvent;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * The computer behaviour of Create's blocks with computer support: OC's components (adapters' environments) attach
 * to it, and with ComputerCraft present it wraps Create's own behaviour, so CC computers keep their peripheral.
 * <p>
 * Create's blocks act differently while a computer is attached (a display link only shows what the computer wrote,
 * a sequenced gearshift ignores redstone, ...): that's while either kind is. The inherited flag is CC's (set by
 * Create's peripheral through the block entity's behaviour, which is this one) and, on the client, the synced
 * combined state; only CC's part is saved, as OC's components attach again on load.
 */
public final class OCComputerBehaviour extends AbstractComputerBehaviour {

    private final @Nullable AbstractComputerBehaviour delegate;
    private final Set<Attachment> attachments = new CopyOnWriteArraySet<>();

    OCComputerBehaviour(SmartBlockEntity blockEntity, @Nullable AbstractComputerBehaviour delegate) {
        super(blockEntity);
        this.delegate = delegate;
    }

    /**
     * Attaches an OC component. Returns whether it's the first computer of either kind, for setup like Create's
     * peripherals do (clearing nixie tubes).
     */
    boolean attach(Attachment attachment) {
        boolean first = !hasAttachedComputer();
        if (attachments.add(attachment)) {
            sync();
        }
        return first;
    }

    /** Detaches an OC component. Returns whether no computer of either kind is attached any more. */
    boolean detach(Attachment attachment) {
        if (attachments.remove(attachment)) {
            sync();
            return !hasAttachedComputer();
        }
        return false;
    }

    private void sync() {
        if (getWorld() != null && !getWorld().isClientSide()) {
            AllPackets.getChannel().send(PacketDistributor.ALL.noArg(),
                    new AttachedComputerPacket(getPos(), hasAttachedComputer()));
        }
    }

    @Override
    public boolean hasAttachedComputer() {
        return super.hasAttachedComputer() || !attachments.isEmpty();
    }

    @Override
    public void setHasAttachedComputer(boolean hasAttachedComputer) {
        super.setHasAttachedComputer(hasAttachedComputer);
        if (!hasAttachedComputer && !attachments.isEmpty()) {
            sync();
        }
    }

    @Override
    public void write(CompoundTag nbt, boolean clientPacket) {
        super.write(nbt, clientPacket);
        if (clientPacket) {
            nbt.putBoolean("HasAttachedComputer", hasAttachedComputer());
        }
    }

    @Override
    public void prepareComputerEvent(@NotNull ComputerEvent event) {
        if (delegate != null) {
            delegate.prepareComputerEvent(event);
        }
        for (Attachment attachment : attachments) {
            attachment.onComputerEvent(event);
        }
    }

    @Override
    public <T> boolean isPeripheralCap(Capability<T> cap) {
        return delegate != null && delegate.isPeripheralCap(cap);
    }

    @Override
    public <T> LazyOptional<T> getPeripheralCapability() {
        return delegate != null ? delegate.getPeripheralCapability() : LazyOptional.empty();
    }

    @Override
    public void removePeripheral() {
        if (delegate != null) {
            delegate.removePeripheral();
        }
    }

    interface Attachment {

        void onComputerEvent(ComputerEvent event);
    }
}
