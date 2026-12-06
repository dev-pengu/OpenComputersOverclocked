package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.client.render.CaseRenderer;
import io.pengudev.opencomputers.client.render.ChargerRenderer;
import io.pengudev.opencomputers.client.render.DiskDriveRenderer;
import io.pengudev.opencomputers.client.render.HologramRenderer;
import io.pengudev.opencomputers.client.render.MicrocontrollerRenderer;
import io.pengudev.opencomputers.client.render.PowerDistributorRenderer;
import io.pengudev.opencomputers.client.render.PrinterRenderer;
import io.pengudev.opencomputers.client.render.RackRenderer;
import io.pengudev.opencomputers.client.render.RaidRenderer;
import io.pengudev.opencomputers.client.render.RelayRenderer;
import io.pengudev.opencomputers.client.render.RobotRenderer;
import io.pengudev.opencomputers.client.render.ScreenRenderer;
import io.pengudev.opencomputers.client.render.TransposerRenderer;
import io.pengudev.opencomputers.common.blockentity.AdapterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.AssemblerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CapacitorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CarpetedCapacitorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ChargerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.CreativeRfGeneratorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DisassemblerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.GeolyzerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.blockentity.KeyboardBlockEntity;
import io.pengudev.opencomputers.common.blockentity.MicrocontrollerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.MotionSensorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.NetSplitterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PowerAcceptorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PowerDistributorBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PrintBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RaidBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.blockentity.TransposerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;

import com.tterrag.registrate.util.entry.BlockEntityEntry;

public class OCBlockEntities {

    public static final BlockEntityEntry<CaseBlockEntity> CASE = OCRegistration.REGISTRATE
            .<CaseBlockEntity>blockEntity("case", (type, pos, state) -> new CaseBlockEntity(pos, state))
            .validBlocks(OCBlocks.CASE_0, OCBlocks.CASE_1, OCBlocks.CASE_2, OCBlocks.CASE_3)
            .renderer(() -> CaseRenderer::new)
            .register();

    public static final BlockEntityEntry<ScreenBlockEntity> SCREEN = OCRegistration.REGISTRATE
            .<ScreenBlockEntity>blockEntity("screen", (type, pos, state) -> new ScreenBlockEntity(pos, state))
            .validBlocks(OCBlocks.SCREEN_0, OCBlocks.SCREEN_1, OCBlocks.SCREEN_2)
            .renderer(() -> ScreenRenderer::new)
            .register();

    public static final BlockEntityEntry<HologramBlockEntity> HOLOGRAM = OCRegistration.REGISTRATE
            .<HologramBlockEntity>blockEntity("hologram", (type, pos, state) -> new HologramBlockEntity(pos, state))
            .validBlocks(OCBlocks.HOLOGRAM_0, OCBlocks.HOLOGRAM_1)
            .renderer(() -> HologramRenderer::new)
            .register();

    public static final BlockEntityEntry<CableBlockEntity> CABLE = OCRegistration.REGISTRATE
            .<CableBlockEntity>blockEntity("cable", (type, pos, state) -> new CableBlockEntity(pos, state))
            .validBlocks(OCBlocks.CABLE)
            .register();

    public static final BlockEntityEntry<AdapterBlockEntity> ADAPTER = OCRegistration.REGISTRATE
            .<AdapterBlockEntity>blockEntity("adapter", (type, pos, state) -> new AdapterBlockEntity(pos, state))
            .validBlocks(OCBlocks.ADAPTER)
            .register();

    public static final BlockEntityEntry<RedstoneIOBlockEntity> REDSTONE_IO = OCRegistration.REGISTRATE
            .<RedstoneIOBlockEntity>blockEntity("redstone_io",
                    (type, pos, state) -> new RedstoneIOBlockEntity(pos, state))
            .validBlocks(OCBlocks.REDSTONE_IO)
            .register();

    public static final BlockEntityEntry<GeolyzerBlockEntity> GEOLYZER = OCRegistration.REGISTRATE
            .<GeolyzerBlockEntity>blockEntity("geolyzer", (type, pos, state) -> new GeolyzerBlockEntity(pos, state))
            .validBlocks(OCBlocks.GEOLYZER)
            .register();

    public static final BlockEntityEntry<MotionSensorBlockEntity> MOTION_SENSOR = OCRegistration.REGISTRATE
            .<MotionSensorBlockEntity>blockEntity("motion_sensor",
                    (type, pos, state) -> new MotionSensorBlockEntity(pos, state))
            .validBlocks(OCBlocks.MOTION_SENSOR)
            .register();

    public static final BlockEntityEntry<TransposerBlockEntity> TRANSPOSER = OCRegistration.REGISTRATE
            .<TransposerBlockEntity>blockEntity("transposer",
                    (type, pos, state) -> new TransposerBlockEntity(pos, state))
            .validBlocks(OCBlocks.TRANSPOSER)
            .renderer(() -> TransposerRenderer::new)
            .register();

    public static final BlockEntityEntry<RackBlockEntity> RACK = OCRegistration.REGISTRATE
            .<RackBlockEntity>blockEntity("rack", (type, pos, state) -> new RackBlockEntity(pos, state))
            .validBlocks(OCBlocks.RACK)
            .renderer(() -> RackRenderer::new)
            .register();

    public static final BlockEntityEntry<RelayBlockEntity> RELAY = OCRegistration.REGISTRATE
            .<RelayBlockEntity>blockEntity("relay", (type, pos, state) -> new RelayBlockEntity(pos, state))
            .validBlocks(OCBlocks.RELAY)
            .renderer(() -> RelayRenderer::new)
            .register();

    public static final BlockEntityEntry<NetSplitterBlockEntity> NET_SPLITTER = OCRegistration.REGISTRATE
            .<NetSplitterBlockEntity>blockEntity("net_splitter",
                    (type, pos, state) -> new NetSplitterBlockEntity(pos, state))
            .validBlocks(OCBlocks.NET_SPLITTER)
            .register();

    public static final BlockEntityEntry<CapacitorBlockEntity> CAPACITOR = OCRegistration.REGISTRATE
            .<CapacitorBlockEntity>blockEntity("capacitor", (type, pos, state) -> new CapacitorBlockEntity(pos, state))
            .validBlocks(OCBlocks.CAPACITOR)
            .register();

    public static final BlockEntityEntry<PrinterBlockEntity> PRINTER = OCRegistration.REGISTRATE
            .<PrinterBlockEntity>blockEntity("printer", (type, pos, state) -> new PrinterBlockEntity(pos, state))
            .validBlocks(OCBlocks.PRINTER)
            .renderer(() -> PrinterRenderer::new)
            .register();

    public static final BlockEntityEntry<PrintBlockEntity> PRINT = OCRegistration.REGISTRATE
            .<PrintBlockEntity>blockEntity("print", (type, pos, state) -> new PrintBlockEntity(pos, state))
            .validBlocks(OCBlocks.PRINT, OCBlocks.BEACON_PRINT)
            .register();

    public static final BlockEntityEntry<DisassemblerBlockEntity> DISASSEMBLER = OCRegistration.REGISTRATE
            .<DisassemblerBlockEntity>blockEntity("disassembler",
                    (type, pos, state) -> new DisassemblerBlockEntity(pos, state))
            .validBlocks(OCBlocks.DISASSEMBLER)
            .register();

    public static final BlockEntityEntry<CarpetedCapacitorBlockEntity> CARPETED_CAPACITOR = OCRegistration.REGISTRATE
            .<CarpetedCapacitorBlockEntity>blockEntity("carpeted_capacitor",
                    (type, pos, state) -> new CarpetedCapacitorBlockEntity(pos, state))
            .validBlocks(OCBlocks.CARPETED_CAPACITOR)
            .register();

    public static final BlockEntityEntry<PowerDistributorBlockEntity> POWER_DISTRIBUTOR = OCRegistration.REGISTRATE
            .<PowerDistributorBlockEntity>blockEntity("power_distributor",
                    (type, pos, state) -> new PowerDistributorBlockEntity(pos, state))
            .validBlocks(OCBlocks.POWER_DISTRIBUTOR)
            .renderer(() -> PowerDistributorRenderer::new)
            .register();

    public static final BlockEntityEntry<PowerAcceptorBlockEntity> POWER_ACCEPTOR = OCRegistration.REGISTRATE
            .<PowerAcceptorBlockEntity>blockEntity("power_acceptor",
                    (type, pos, state) -> new PowerAcceptorBlockEntity(pos, state))
            .validBlocks(OCBlocks.POWER_ACCEPTOR)
            .register();

    public static final BlockEntityEntry<CreativeRfGeneratorBlockEntity> CREATIVE_RF_GENERATOR = OCRegistration.REGISTRATE
            .<CreativeRfGeneratorBlockEntity>blockEntity("creative_rf_generator",
                    (type, pos, state) -> new CreativeRfGeneratorBlockEntity(pos, state))
            .validBlocks(OCBlocks.CREATIVE_RF_GENERATOR)
            .register();

    public static final BlockEntityEntry<WaypointBlockEntity> WAYPOINT = OCRegistration.REGISTRATE
            .<WaypointBlockEntity>blockEntity("waypoint", (type, pos, state) -> new WaypointBlockEntity(pos, state))
            .validBlocks(OCBlocks.WAYPOINT)
            .register();

    public static final BlockEntityEntry<ChargerBlockEntity> CHARGER = OCRegistration.REGISTRATE
            .<ChargerBlockEntity>blockEntity("charger", (type, pos, state) -> new ChargerBlockEntity(pos, state))
            .validBlocks(OCBlocks.CHARGER)
            .renderer(() -> ChargerRenderer::new)
            .register();

    public static final BlockEntityEntry<AssemblerBlockEntity> ASSEMBLER = OCRegistration.REGISTRATE
            .<AssemblerBlockEntity>blockEntity("assembler", (type, pos, state) -> new AssemblerBlockEntity(pos, state))
            .validBlocks(OCBlocks.ASSEMBLER)
            .register();

    public static final BlockEntityEntry<RobotBlockEntity> ROBOT = OCRegistration.REGISTRATE
            .<RobotBlockEntity>blockEntity("robot", (type, pos, state) -> new RobotBlockEntity(pos, state))
            .validBlocks(OCBlocks.ROBOT)
            .renderer(() -> RobotRenderer::new)
            .register();

    public static final BlockEntityEntry<MicrocontrollerBlockEntity> MICROCONTROLLER = OCRegistration.REGISTRATE
            .<MicrocontrollerBlockEntity>blockEntity("microcontroller",
                    (type, pos, state) -> new MicrocontrollerBlockEntity(pos, state))
            .validBlocks(OCBlocks.MICROCONTROLLER)
            .renderer(() -> MicrocontrollerRenderer::new)
            .register();

    public static final BlockEntityEntry<DiskDriveBlockEntity> DISK_DRIVE = OCRegistration.REGISTRATE
            .<DiskDriveBlockEntity>blockEntity("disk_drive", (type, pos, state) -> new DiskDriveBlockEntity(pos, state))
            .validBlocks(OCBlocks.DISK_DRIVE)
            .renderer(() -> DiskDriveRenderer::new)
            .register();

    public static final BlockEntityEntry<RaidBlockEntity> RAID = OCRegistration.REGISTRATE
            .<RaidBlockEntity>blockEntity("raid", (type, pos, state) -> new RaidBlockEntity(pos, state))
            .validBlocks(OCBlocks.RAID)
            .renderer(() -> RaidRenderer::new)
            .register();

    public static final BlockEntityEntry<KeyboardBlockEntity> KEYBOARD = OCRegistration.REGISTRATE
            .<KeyboardBlockEntity>blockEntity("keyboard", (type, pos, state) -> new KeyboardBlockEntity(pos, state))
            .validBlocks(OCBlocks.KEYBOARD)
            .register();

    public static void init() {}
}
