package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.client.render.ScreenRenderer;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.KeyboardBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;

import com.tterrag.registrate.util.entry.BlockEntityEntry;

public class OCBlockEntities {

    public static final BlockEntityEntry<CaseBlockEntity> CASE = OCRegistration.REGISTRATE
            .<CaseBlockEntity>blockEntity("case", (type, pos, state) -> new CaseBlockEntity(pos, state))
            .validBlocks(OCBlocks.CASE_0, OCBlocks.CASE_1, OCBlocks.CASE_2, OCBlocks.CASE_3)
            .register();

    public static final BlockEntityEntry<ScreenBlockEntity> SCREEN = OCRegistration.REGISTRATE
            .<ScreenBlockEntity>blockEntity("screen", (type, pos, state) -> new ScreenBlockEntity(pos, state))
            .validBlocks(OCBlocks.SCREEN_0, OCBlocks.SCREEN_1, OCBlocks.SCREEN_2)
            .renderer(() -> ScreenRenderer::new)
            .register();

    public static final BlockEntityEntry<CableBlockEntity> CABLE = OCRegistration.REGISTRATE
            .<CableBlockEntity>blockEntity("cable", (type, pos, state) -> new CableBlockEntity(pos, state))
            .validBlocks(OCBlocks.CABLE)
            .register();

    public static final BlockEntityEntry<DiskDriveBlockEntity> DISK_DRIVE = OCRegistration.REGISTRATE
            .<DiskDriveBlockEntity>blockEntity("disk_drive", (type, pos, state) -> new DiskDriveBlockEntity(pos, state))
            .validBlocks(OCBlocks.DISK_DRIVE)
            .register();

    public static final BlockEntityEntry<KeyboardBlockEntity> KEYBOARD = OCRegistration.REGISTRATE
            .<KeyboardBlockEntity>blockEntity("keyboard", (type, pos, state) -> new KeyboardBlockEntity(pos, state))
            .validBlocks(OCBlocks.KEYBOARD)
            .register();

    public static void init() {}
}
