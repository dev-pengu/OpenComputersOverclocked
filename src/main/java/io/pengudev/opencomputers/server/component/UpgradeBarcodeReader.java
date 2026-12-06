package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.tablet.TabletUse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The {@code barcode_reader} component of an analyzer installed as an upgrade. It has no callbacks: when a tablet
 * is held on a block, it adds the block's components' types and addresses to the {@code tablet_use} signal, as
 * {@code analyzed}.
 */
public class UpgradeBarcodeReader extends ManagedEnvironment implements DeviceInfo {

    public UpgradeBarcodeReader() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("barcode_reader")
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Barcode reader upgrade",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Readerizer Deluxe");
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        TabletUse use = TabletUse.of(message);
        if (use == null) {
            return;
        }
        BlockEntity blockEntity = use.player().level().getBlockEntity(use.pos());
        if (blockEntity instanceof Analyzable analyzable) {
            add(analyzable.onAnalyze(use.stack(),
                    new UseOnContext(use.player(), InteractionHand.MAIN_HAND, use.hit())), use.data());
        } else if (blockEntity instanceof SidedEnvironment sided) {
            add(new Node[] { sided.sidedNode(use.side()) }, use.data());
        } else if (blockEntity instanceof Environment environment) {
            add(new Node[] { environment.node() }, use.data());
        }
    }

    private static void add(@Nullable Node[] nodes, CompoundTag data) {
        if (nodes == null) {
            return;
        }
        ListTag analyzed = new ListTag();
        for (Node node : nodes) {
            if (node == null) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            if (node instanceof Component component) {
                entry.putString("type", component.name());
            }
            if (node.address() != null && !node.address().isEmpty()) {
                entry.putString("address", node.address());
            }
            analyzed.add(entry);
        }
        data.put("analyzed", analyzed);
    }
}
