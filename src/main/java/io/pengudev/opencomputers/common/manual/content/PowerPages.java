package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

/** The manual's power: getting energy into networks, storing it, generating it and charging devices. */
public final class PowerPages {

    private PowerPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("power", "Power", category -> category
                .description("Getting energy into networks, storing it, and charging devices.")
                .icon(OCBlocks.CAPACITOR)
                .entry("capacitor", "Capacitor", entry -> entry
                        .spotlight(OCBlocks.CAPACITOR,
                                "The capacitor stores energy to be used by the network, acting as an energy buffer when " +
                                        "needed.")
                        .crafting(OCBlocks.CAPACITOR)
                        .text("Unlike conversion from other mod's energy to OpenComputers' internal energy type (using a " +
                                "$(l:power/power_acceptor)power acceptor$(/l) for example), transferring energy inside a " +
                                "single subnetwork is instantaneous. Having an internal energy buffer will be useful for " +
                                "tasks that require a lot of energy, such as $(l:assembly/assembler)assembling$(/l) and/or " +
                                "$(l:power/charger)charging$(/l) devices such as $(l:computers/robot)robots$(/l) or " +
                                "$(l:computers/drone)drones$(/l).")
                        .text("The storage efficiency of capacitors increases with the number of capacitors in direct " +
                                "contact or in the vicinity. For example, two capacitors directly next to each other will " +
                                "have a higher storage capacity than the sum of two separated capacitors.")
                        .text("This adjacency bonus applies for capacitors up to two blocks away, and is reduced as the " +
                                "distance between capacitors increases.$(br2)The capacitor can be connected to a " +
                                "$(l:power/power_distributor)power distributor$(/l) to provide power to other " +
                                "$(l:getting_started/computers)computers$(/l) or machines on the network."))
                .entry("carpeted_capacitor", "Carpeted Capacitor", entry -> entry
                        .spotlight(OCBlocks.CARPETED_CAPACITOR,
                                "A $(l:power/capacitor)capacitor$(/l) with a carpet on top. It stores energy like any other " +
                                        "capacitor, and also makes some: two or more sheep, or two or more cats, standing on it " +
                                        "generate energy while they're there, as their feet build up static on the carpet.")
                        .crafting(OCBlocks.CARPETED_CAPACITOR)
                        .text("A single animal makes nothing, and neither does one sheep with one cat. Cats generate twice " +
                                "as much as sheep.$(br2)It isn't much energy: a single computer flashing its screen needs " +
                                "about a dozen carpeted capacitors with two sheep each. Now and then one of the animals gets " +
                                "a small shock for its trouble."))
                .entry("charger", "Charger", entry -> entry
                        .spotlight(OCBlocks.CHARGER,
                                "The charger is used to charge devices such as $(l:computers/robot)robots$(/l), " +
                                        "$(l:computers/drone)drones$(/l) and $(l:computers/tablet)tablets$(/l). A charger has to be " +
                                        "activated by applying a redstone signal to it.")
                        .crafting(OCBlocks.CHARGER)
                        .text("The charge speed is based on the applied redstone signal's strength, with a strength of 15 " +
                                "meaning a charge speed of 100%.$(br2)Note that this logic can be inversed by hitting the " +
                                "charger with a $(l:tools/wrench)wrench$(/l).")
                        .text("In inversed mode, the charger defaults to 100% charge speed, decreasing in charge speed as " +
                                "the strength of the redstone signal increases.$(br2)Chargers also charge the players " +
                                "standing next to them: the chargeable items in their inventories, and their " +
                                "$(l:other/nanomachines)nanomachines$(/l).")
                        .text("When a $(l:computers/tablet)tablet$(/l) is placed in the charger, the first " +
                                "$(l:parts/hard_disk_drive)hard drive$(/l) is also exposed to " +
                                "$(l:getting_started/computers)computers$(/l) connected to the charger, similar to how " +
                                "$(l:parts/floppy_disk)floppies$(/l) in $(l:io/disk_drive)disk drives$(/l) are. This allows " +
                                "transferring of data between the $(l:getting_started/computers)computer$(/l) and " +
                                "$(l:computers/tablet)tablet$(/l)."))
                .entry("power_acceptor", "Power Acceptor", entry -> entry
                        .spotlight(OCBlocks.POWER_ACCEPTOR,
                                "The power acceptor is the fastest way to bring RF (Forge Energy) from other mods' " +
                                        "generators, cables and batteries into OpenComputers' internal energy. Connect RF to any of " +
                                        "its sides, and it feeds the network it's part of.")
                        .crafting(OCBlocks.POWER_ACCEPTOR)
                        .text("Many blocks, such as $(l:computers/case)computer cases$(/l), " +
                                "$(l:power/charger)chargers$(/l) and the $(l:assembly/assembler)assembler$(/l), accept RF " +
                                "directly, each at its own rate. If you only run a simple computer, you probably won't need " +
                                "an acceptor. If you have a large capacitor bank that you only drain every now and then, you " +
                                "probably won't need one, either.")
                        .text("However, if you wish to power an $(l:assembly/assembler)assembler$(/l) or " +
                                "$(l:power/charger)charger$(/l) quickly, it is usually a good idea to use an acceptor " +
                                "instead of directly connecting them to external power."))
                .entry("power_distributor", "Power Distributor", entry -> entry
                        .spotlight(OCBlocks.POWER_DISTRIBUTOR,
                                "The power distributor distributes a shared power storage (such as a " +
                                        "$(l:power/capacitor)capacitor$(/l)), allowing several subnetworks to share their energy " +
                                        "without components being exposed to computers in other networks.")
                        .crafting(OCBlocks.POWER_DISTRIBUTOR)
                        .text("It operates by regularly \"balancing\" the energy in all subnetworks it is connected to, so " +
                                "that the $(o)relative$() amount of energy is the same in them."))
                .entry("pocket_generator", "Pocket Generator", entry -> entry
                        .spotlight(OCItems.POCKET_GENERATOR,
                                "The pocket generator burns furnace fuel, such as coal, charcoal or wood, for RF (Forge " +
                                        "Energy) while it's in your inventory. It only burns fuel while it isn't full, so nothing " +
                                        "goes to waste.")
                        .crafting(OCItems.POCKET_GENERATOR)
                        .text("It keeps your $(l:other/nanomachines)nanomachines$(/l) topped up, and charges the other RF " +
                                "items in your inventory, held ones first. Sneak and use it to switch charging items off and " +
                                "on; your nanomachines are always charged.$(br2)Use it to open its fuel slot, or right-click " +
                                "it with fuel in your inventory to put the fuel in.")
                        .text("Its GUI also shows how full it is, and has a button to switch charging items off and " +
                                "on.$(br2)It takes RF from other mods too, so wireless chargers that charge the items in " +
                                "your inventory fill it, and through it, your nanomachines."))
                .entry("creative_rf_generator", "Creative RF Generator", entry -> entry
                        .spotlight(OCBlocks.CREATIVE_RF_GENERATOR,
                                "A creative-mode block that produces RF (Forge Energy) without end, and pushes it into the " +
                                        "blocks next to it.")
                        .text("It's handy for testing builds without setting up a real power supply: place it next to a " +
                                "$(l:computers/case)computer case$(/l), $(l:power/power_acceptor)power acceptor$(/l) or " +
                                "anything else that accepts RF.")));
    }
}
