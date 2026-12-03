package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.integration.ModIntegration;

/** The manual's cables, net splitters and relays. */
public final class NetworkingPages {

    private static final String FACADES = "To hide cables, cover their sides with facades: surround a block with four " +
            "iron nuggets (above, below, left and right) to get four facades of it. Use a facade on a placed cable to " +
            "cover the side you click; each side can have a facade of a different block. Any full block without a " +
            "block entity works, glass too.";

    private NetworkingPages() {}

    public static void define(ManualContentBuilder book) {
        book.category(
                "networking",
                "Networking",
                category -> category
                        .description("Connecting computers and components, and splitting networks apart.")
                        .icon(OCBlocks.CABLE)
                        .entry(
                                "cable",
                                "Cable",
                                entry -> RecipeSetPages.crafting(entry
                                        .spotlight(
                                                OCBlocks.CABLE,
                                                "The cable serves as a way of connecting $(l:getting_started/computers)computers$(/l) and " +
                                                        "machines that are far apart."),
                                        "Cables are", OCBlocks.CABLE)
                                        .text(
                                                "If you have a compact build where all components touch each other (directly or indirectly, " +
                                                        "most blocks also behave the same way as cables) you will usually not need " +
                                                        "cables.$(br2)Cables can be colored using any kind of dye.")
                                        .text(
                                                "Colored cables will only connect to cables of the same color and to light gray colored " +
                                                        "cables - the default color. This can be useful for running cables for multiple subnetworks " +
                                                        "in parallel, without using covers.")
                                        .text(
                                                "To color many cables at once, surround a dye with eight cables of any color in a " +
                                                        "crafting grid. Surround a water bucket with them instead to wash the color off, back to " +
                                                        "the default light gray.")
                                        .crafting(
                                                Constants.resource("dye_red_cables"),
                                                Constants.resource("wash_cables"),
                                                null)
                                        .page(
                                                new ManualPage.Text(
                                                        FACADES,
                                                        null,
                                                        null,
                                                        "!" + ModIntegration.AE2.getManualFlag()))
                                        .page(
                                                new ManualPage.Text(
                                                        FACADES + " Applied Energistics 2's facades go on cables too.",
                                                        null,
                                                        null,
                                                        "&" + ModIntegration.AE2.getManualFlag() + ",!" +
                                                                Facades.AE2_MANUAL_FLAG))
                                        .page(
                                                new ManualPage.Text(
                                                        "To hide cables, cover their sides with Applied Energistics 2's facades. Use a " +
                                                                "facade on a placed cable to cover the side you click; each side can have a " +
                                                                "facade of a different block. Any full block without a block entity works, glass " +
                                                                "too.",
                                                        null,
                                                        null,
                                                        Facades.AE2_MANUAL_FLAG))
                                        .text(
                                                "Cables still connect through facades on every side. Sneak and use a wrench (e.g. " +
                                                        "the $(l:tools/wrench)scrench$(/l)) on a facade to take it off; breaking the cable " +
                                                        "drops it with all of its facades."))
                        .entry(
                                "net_splitter",
                                "Net Splitter",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.NET_SPLITTER,
                                                "The net splitter is a device that allows controlling connectivity between subnetworks. " +
                                                        "Unlike the $(l:networking/relay)relay$(/l) or $(l:power/power_acceptor)power acceptor$(/l) " +
                                                        "it directly connects adjacent subnetworks, i.e. components can be accessed.")
                                        .crafting(OCBlocks.NET_SPLITTER)
                                        .text(
                                                "Each side's connectivity can be toggled using a wrench (e.g. the " +
                                                        "$(l:tools/wrench)scrench$(/l)). When a redstone signal is applied to the net splitter, all " +
                                                        "sides' connectivity is inverted.$(br2)This block can therefore be used to toggle " +
                                                        "connectivity to certain parts of a component network.")
                                        .text(
                                                "Use a $(l:extensions/redstone_io)redstone I/O block$(/l) or " +
                                                        "$(l:cards/redstone_card)redstone cards$(/l) to automate the net splitter."))
                        .entry(
                                "relay",
                                "Relay",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.RELAY,
                                                "The relay can be used to allow different subnetworks to send network messages to each " +
                                                        "other, without exposing components to $(l:getting_started/computers)computers$(/l) in other " +
                                                        "networks.")
                                        .crafting(OCBlocks.RELAY)
                                        .text(
                                                "Keeping components local is usually a good idea, to avoid " +
                                                        "$(l:getting_started/computers)computers$(/l) using the wrong $(l:io/screen)screen$(/l) or " +
                                                        "to avoid component overflows to happen (causing " +
                                                        "$(l:getting_started/computers)computers$(/l) to crash and refuse to boot up).$(br2)The " +
                                                        "relay can be upgraded by inserting a $(l:cards/wireless_network_card)wireless network " +
                                                        "card$(/l) to also relay messages wirelessly.")
                                        .text(
                                                "Wireless messages can be received and relayed by other relays with a wireless network card, " +
                                                        "or by $(l:getting_started/computers)computers$(/l) with a wireless network " +
                                                        "card.$(br2)Alternatively the relay can be upgraded using $(l:cards/linked_card)linked " +
                                                        "cards$(/l).")
                                        .text(
                                                "In this case it will forward messages through the tunnel provided by the linked card, too; " +
                                                        "at the usual cost, so make sure the relay is sufficiently powered.$(br2)Relays do " +
                                                        "$(o)not$() keep track of which packets they forwarded recently, so avoid cycles in your " +
                                                        "network or you may receive the same packet multiple times.")
                                        .text(
                                                "Due to the limited buffer size of relays, sending messages too frequently will result in " +
                                                        "packet loss. You can upgrade your relays to increase the speed with which they relay " +
                                                        "messages, as well as their internal message queue size.")
                                        .text(
                                                "Packets are only re-sent a certain number of times, so chaining an arbitrary number of " +
                                                        "relays is not possible. By default, a packet will be re-sent up to five times.")
                                        .page(
                                                new ManualPage.Text(
                                                        "ComputerCraft computers next to a relay can use it as a $(o)modem$(): " +
                                                                "messages they transmit are network messages, with the reply channel as the first value, " +
                                                                "and network messages on open channels arrive as $(o)modem_message$() events. Only nil, " +
                                                                "booleans, numbers and strings can be sent.$(br2)Like a wired modem, it also offers the " +
                                                                "components on the relay's network as remote peripherals, e.g. using " +
                                                                "$(o)callRemote$().",
                                                        null,
                                                        null,
                                                        ModIntegration.COMPUTERCRAFT.getManualFlag()))));
    }
}
