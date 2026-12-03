package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.block.AdapterBlock;
import io.pengudev.opencomputers.common.block.AssemblerBlock;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.block.CapacitorBlock;
import io.pengudev.opencomputers.common.block.CarpetedCapacitorBlock;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.ChameliumBlock;
import io.pengudev.opencomputers.common.block.ChargerBlock;
import io.pengudev.opencomputers.common.block.CreativeRfGeneratorBlock;
import io.pengudev.opencomputers.common.block.DisassemblerBlock;
import io.pengudev.opencomputers.common.block.DiskDriveBlock;
import io.pengudev.opencomputers.common.block.GeolyzerBlock;
import io.pengudev.opencomputers.common.block.HologramBlock;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.MicrocontrollerBlock;
import io.pengudev.opencomputers.common.block.MotionSensorBlock;
import io.pengudev.opencomputers.common.block.NetSplitterBlock;
import io.pengudev.opencomputers.common.block.PowerAcceptorBlock;
import io.pengudev.opencomputers.common.block.PowerDistributorBlock;
import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.block.PrinterBlock;
import io.pengudev.opencomputers.common.block.RackBlock;
import io.pengudev.opencomputers.common.block.RaidBlock;
import io.pengudev.opencomputers.common.block.RedstoneIOBlock;
import io.pengudev.opencomputers.common.block.RelayBlock;
import io.pengudev.opencomputers.common.block.RobotAfterimageBlock;
import io.pengudev.opencomputers.common.block.RobotBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.block.TransposerBlock;
import io.pengudev.opencomputers.common.block.WaypointBlock;
import io.pengudev.opencomputers.common.item.CableItem;
import io.pengudev.opencomputers.common.item.MicrocontrollerItem;
import io.pengudev.opencomputers.common.item.RaidItem;
import io.pengudev.opencomputers.common.item.RobotItem;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.HologramConfig;
import io.pengudev.opencomputers.datagen.models.BlockModels;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.util.entry.BlockEntry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class OCBlocks {

    private static final Rarity[] RARITIES = { Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC };

    public static final BlockEntry<CaseBlock> CASE_0 = computerCase(0, "Computer Case (Tier 1)");
    public static final BlockEntry<CaseBlock> CASE_1 = computerCase(1, "Computer Case (Tier 2)");
    public static final BlockEntry<CaseBlock> CASE_2 = computerCase(2, "Computer Case (Tier 3)");
    public static final BlockEntry<CaseBlock> CASE_3 = computerCase(3, "Computer Case (Creative)");

    public static final BlockEntry<ScreenBlock> SCREEN_0 = screen(0, "Screen (Tier 1)");
    public static final BlockEntry<ScreenBlock> SCREEN_1 = screen(1, "Screen (Tier 2)");
    public static final BlockEntry<ScreenBlock> SCREEN_2 = screen(2, "Screen (Tier 3)");

    public static final BlockEntry<HologramBlock> HOLOGRAM_0 = hologram(0, "Hologram Projector (Tier 1)");
    public static final BlockEntry<HologramBlock> HOLOGRAM_1 = hologram(1, "Hologram Projector (Tier 2)");

    public static final BlockEntry<CableBlock> CABLE = OCRegistration.REGISTRATE
            .block("cable", CableBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(0.5f).noOcclusion().dynamicShape().sound(SoundType.METAL))
            .lang("Cable")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::cable)
            .loot((loot, block) -> loot.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .add(LootItem.lootTableItem(block)
                            .apply(CopyBlockState.copyState(block).copy(CableBlock.COLOR)))
                    .when(ExplosionCondition.survivesExplosion()))))
            .item(CableItem::new)
            .build()
            .register();

    public static final BlockEntry<AdapterBlock> ADAPTER = OCRegistration.REGISTRATE
            .block("adapter", AdapterBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Adapter")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::adapter)
            .simpleItem()
            .register();

    public static final BlockEntry<RedstoneIOBlock> REDSTONE_IO = OCRegistration.REGISTRATE
            .block("redstone_io", RedstoneIOBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Redstone I/O")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::redstoneIO)
            .simpleItem()
            .register();

    public static final BlockEntry<GeolyzerBlock> GEOLYZER = OCRegistration.REGISTRATE
            .block("geolyzer", GeolyzerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Geolyzer")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::geolyzer)
            .simpleItem()
            .register();

    public static final BlockEntry<MotionSensorBlock> MOTION_SENSOR = OCRegistration.REGISTRATE
            .block("motion_sensor", MotionSensorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Motion Sensor")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models().cubeColumn(ctx.getName(),
                    prov.modLoc("block/motion_sensor_side"), prov.modLoc("block/motion_sensor_top"))))
            .simpleItem()
            .register();

    public static final BlockEntry<TransposerBlock> TRANSPOSER = OCRegistration.REGISTRATE
            .block("transposer", TransposerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noOcclusion())
            .lang("Transposer")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::transposer)
            .simpleItem()
            .register();

    public static final BlockEntry<RackBlock> RACK = OCRegistration.REGISTRATE
            .block("rack", RackBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noOcclusion())
            .lang("Rack")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::rack)
            .simpleItem()
            .register();

    public static final BlockEntry<RelayBlock> RELAY = OCRegistration.REGISTRATE
            .block("relay", RelayBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Relay")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::relay)
            .simpleItem()
            .register();

    public static final BlockEntry<NetSplitterBlock> NET_SPLITTER = OCRegistration.REGISTRATE
            .block("net_splitter", NetSplitterBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noOcclusion())
            .lang("Net Splitter")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::netSplitter)
            .item()
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/net_splitter_item")))
            .build()
            .register();

    public static final BlockEntry<CapacitorBlock> CAPACITOR = OCRegistration.REGISTRATE
            .block("capacitor", CapacitorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Capacitor")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::capacitor)
            .simpleItem()
            .register();

    public static final BlockEntry<CarpetedCapacitorBlock> CARPETED_CAPACITOR = OCRegistration.REGISTRATE
            .block("carpeted_capacitor", CarpetedCapacitorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Carpeted Capacitor")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::carpetedCapacitor)
            .simpleItem()
            .register();

    public static final BlockEntry<PowerDistributorBlock> POWER_DISTRIBUTOR = OCRegistration.REGISTRATE
            .block("power_distributor", PowerDistributorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Power Distributor")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::powerDistributor)
            .simpleItem()
            .register();

    public static final BlockEntry<PowerAcceptorBlock> POWER_ACCEPTOR = OCRegistration.REGISTRATE
            .block("power_acceptor", PowerAcceptorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Power Acceptor")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::powerAcceptor)
            .simpleItem()
            .register();

    public static final BlockEntry<CreativeRfGeneratorBlock> CREATIVE_RF_GENERATOR = OCRegistration.REGISTRATE
            .block("creative_rf_generator", CreativeRfGeneratorBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(-1, 3600000).noLootTable())
            .lang("Creative RF Generator")
            .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(),
                    prov.models().cubeAll(ctx.getName(), prov.modLoc("block/creative_rf_generator"))))
            .item()
            .properties(p -> p.rarity(net.minecraft.world.item.Rarity.EPIC))
            .build()
            .register();

    public static final BlockEntry<WaypointBlock> WAYPOINT = OCRegistration.REGISTRATE
            .block("waypoint", WaypointBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Waypoint")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::waypoint)
            .simpleItem()
            .register();

    public static final BlockEntry<ChargerBlock> CHARGER = OCRegistration.REGISTRATE
            .block("charger", ChargerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Charger")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::charger)
            .simpleItem()
            .register();

    public static final BlockEntry<AssemblerBlock> ASSEMBLER = OCRegistration.REGISTRATE
            .block("assembler", AssemblerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noOcclusion())
            .lang("Electronics Assembler")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::assembler)
            .simpleItem()
            .register();

    public static final BlockEntry<DisassemblerBlock> DISASSEMBLER = OCRegistration.REGISTRATE
            .block("disassembler", DisassemblerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Disassembler")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::disassembler)
            .simpleItem()
            .register();

    public static final BlockEntry<RobotBlock> ROBOT = OCRegistration.REGISTRATE
            .block("robot", RobotBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 10).noLootTable().noOcclusion().dynamicShape())
            .lang("Robot")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::particleOnly)
            .item(RobotItem::new)
            .model((ctx, prov) -> BlockModels.rendererItem(ctx, prov))
            .build()
            .register();

    public static final BlockEntry<RobotAfterimageBlock> ROBOT_AFTERIMAGE = OCRegistration.REGISTRATE
            .block("robot_afterimage", RobotAfterimageBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(-1, 3600000).noLootTable().noOcclusion().noCollission().air())
            .lang("Robot")
            .blockstate(BlockModels::particleOnly)
            .register();

    public static final BlockEntry<MicrocontrollerBlock> MICROCONTROLLER = OCRegistration.REGISTRATE
            .block("microcontroller", MicrocontrollerBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noLootTable())
            .lang("Microcontroller")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::microcontroller)
            .item(MicrocontrollerItem::new)
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/microcontroller")))
            .build()
            .register();

    public static final BlockEntry<DiskDriveBlock> DISK_DRIVE = OCRegistration.REGISTRATE
            .block("disk_drive", DiskDriveBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5))
            .lang("Disk Drive")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::diskDrive)
            .simpleItem()
            .register();

    public static final BlockEntry<RaidBlock> RAID = OCRegistration.REGISTRATE
            .block("raid", RaidBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noLootTable())
            .lang("Raid")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::raid)
            .item(RaidItem::new)
            .build()
            .register();

    public static final BlockEntry<KeyboardBlock> KEYBOARD = OCRegistration.REGISTRATE
            .block("keyboard", KeyboardBlock::new)
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.strength(1).noOcclusion())
            .lang("Keyboard")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::keyboard)
            .simpleItem()
            .register();

    public static final Map<DyeColor, BlockEntry<ChameliumBlock>> CHAMELIUM_BLOCKS = chameliumBlocks();

    private static Map<DyeColor, BlockEntry<ChameliumBlock>> chameliumBlocks() {
        Map<DyeColor, BlockEntry<ChameliumBlock>> blocks = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            String name = color.getSerializedName() + "_chamelium_block";
            blocks.put(color, OCRegistration.REGISTRATE
                    .block(name, p -> new ChameliumBlock(p, color))
                    .initialProperties(() -> Blocks.STONE)
                    .properties(p -> p.mapColor(color).strength(2, 5))
                    .lang(RegistrateLangProvider.toEnglishName(name))
                    .tag(BlockTags.MINEABLE_WITH_PICKAXE, ChameliumBlock.BLOCKS)
                    .blockstate(BlockModels::chameliumBlock)
                    .item()
                    .tag(ChameliumBlock.ITEMS)
                    .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/chamelium_block")))
                    .build()
                    .register());
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static BlockEntry<CaseBlock> computerCase(int tier, String displayName) {
        return OCRegistration.REGISTRATE
                .block("case_" + tier, p -> new CaseBlock(p, tier))
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.strength(2, 5))
                .lang(displayName)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate(BlockModels::computerCase)
                .item()
                .properties(p -> p.rarity(RARITIES[tier]))
                .build()
                .register();
    }

    private static BlockEntry<ScreenBlock> screen(int tier, String displayName) {
        return OCRegistration.REGISTRATE
                .block("screen_" + tier, p -> new ScreenBlock(p, tier))
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.strength(2, 5).lightLevel(state -> 5))
                .lang(displayName)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate(BlockModels::screen)
                .item()
                .properties(p -> p.rarity(RARITIES[tier]))
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/screen_item")))
                .build()
                .register();
    }

    private static BlockEntry<HologramBlock> hologram(int tier, String displayName) {
        // Light is part of the block's states, made when it's registered, so the setting needs a restart.
        boolean light = ConfigModules.get(HologramConfig.class).emitLight;
        return OCRegistration.REGISTRATE
                .block("hologram_" + tier, p -> new HologramBlock(p, tier))
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.strength(2, 5).noOcclusion().lightLevel(state -> light ? 15 : 0))
                .lang(displayName)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate(BlockModels::hologram)
                .item()
                .properties(p -> p.rarity(RARITIES[tier]))
                .build()
                .register();
    }

    // ----------------------------------------------------------------------- //
    // 3D printing

    public static final BlockEntry<PrinterBlock> PRINTER = OCRegistration.REGISTRATE
            .block("printer", PrinterBlock::new)
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(2, 5).noOcclusion())
            .lang("3D Printer")
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate(BlockModels::printer)
            .simpleItem()
            .register();

    public static final BlockEntry<PrintBlock> PRINT = print("print", false);

    public static final BlockEntry<PrintBlock> BEACON_PRINT = print("beacon_print", true);

    private static BlockEntry<PrintBlock> print(String name, boolean beaconBase) {
        var builder = OCRegistration.REGISTRATE
                .block(name, PrintBlock::new)
                .properties(p -> p.mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1).noOcclusion()
                        .dynamicShape().lightLevel(state -> state.getValue(PrintBlock.LIGHT)))
                .lang("3D Print")
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate(BlockModels::print)
                .loot((loot, block) -> loot.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(OCItems.PRINT.get())
                                .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                        .copy(PrintData.TAG, PrintData.TAG)))
                        .when(ExplosionCondition.survivesExplosion()))));
        if (beaconBase) {
            builder = builder.tag(BlockTags.BEACON_BASE_BLOCKS);
        }
        return builder.register();
    }

    public static void init() {}
}
