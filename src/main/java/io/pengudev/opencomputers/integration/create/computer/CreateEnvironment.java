package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import com.simibubi.create.compat.computercraft.AbstractComputerBehaviour;
import com.simibubi.create.compat.computercraft.events.ComputerEvent;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * One of Create's blocks with computer support, as a component: the methods Create gives ComputerCraft, under the
 * peripheral's type in snake case (e.g. {@code create_speedometer}). While on a network, it's attached to the block
 * like a CC computer would be, which puts the block under computer control, and the block's events are signals,
 * with the component's address first, like CC's events have the peripheral's name.
 */
abstract class CreateEnvironment<T extends SmartBlockEntity> extends ManagedBlockEntityEnvironment<T>
                                implements NamedBlock, OCComputerBehaviour.Attachment {

    private final String name;
    private boolean attached;

    CreateEnvironment(T blockEntity, String name) {
        super(blockEntity, name);
        this.name = name;
    }

    @Override
    public String preferredName() {
        return name;
    }

    @Override
    public int priority() {
        return 1;
    }

    private OCComputerBehaviour behaviour() {
        return (OCComputerBehaviour) BlockEntityBehaviour.get(target, AbstractComputerBehaviour.TYPE);
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node() && !attached) {
            attached = true;
            onAttach();
            if (behaviour().attach(this)) {
                onFirstAttach();
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node() && attached) {
            attached = false;
            if (behaviour().detach(this)) {
                onLastDetach();
            }
            onDetach();
        }
    }

    protected void onAttach() {}

    protected void onDetach() {}

    protected void onFirstAttach() {}

    protected void onLastDetach() {}

    @Override
    public void onComputerEvent(ComputerEvent event) {}

    protected final void signal(String name, Object... args) {
        Object[] message = new Object[args.length + 1];
        message[0] = name;
        System.arraycopy(args, 0, message, 1, args.length);
        node().sendToReachable("computer.signal", message);
    }
}
