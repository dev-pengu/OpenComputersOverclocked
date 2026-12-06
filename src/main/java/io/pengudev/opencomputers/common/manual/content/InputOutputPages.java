package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.integration.ModIntegration;

import static io.pengudev.opencomputers.api.manual.ManualEntryBuilder.tier;

/** The manual's input and output: screens, keyboards, hologram projectors and disk drives. */
public final class InputOutputPages {

    private InputOutputPages() {}

    public static void define(ManualContentBuilder book) {
        book.category(
                "io",
                "Input and Output",
                category -> category
                        .description("Screens, keyboards, holograms and disk drives.")
                        .icon(OCBlocks.SCREEN_1)
                        .entry(
                                "hologram",
                                "Hologram Projector",
                                entry -> entry
                                        .icon(OCBlocks.HOLOGRAM_0)
                                        .text("The hologram projector is a volumetric display, i.e. it provides a three dimensional array " +
                                                "of voxels that can be individually enabled or disabled by a connected " +
                                                "$(l:getting_started/computers)computer$(/l).")
                                        .tiers(
                                                tier("Tier 1", OCBlocks.HOLOGRAM_0, "Shows voxels in one color."),
                                                tier("Tier 2", OCBlocks.HOLOGRAM_1,
                                                        "The same resolution, with voxels in three user-definable colors."))
                                        .text(
                                                "The second tier projector, while having the same resolution as the tier 1 projector, " +
                                                        "supports displaying the individual voxels in three different user-definable " +
                                                        "colors.$(br2)Holograms can be rotated along their vertical axis by hitting them with a " +
                                                        "$(l:tools/wrench)wrench$(/l) on their top or bottom.")
                                        .text(
                                                "This can save some effort, so that the output doesn't have to be transformed on the " +
                                                        "software side. Holograms can also be scaled up or down as desired."))
                        .entry(
                                "keyboard",
                                "Keyboard",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.KEYBOARD,
                                                "A keyboard is needed to type text on $(l:io/screen)screens$(/l), be they in the world or " +
                                                        "built into devices such as $(l:computers/robot)robots$(/l) or " +
                                                        "$(l:computers/tablet)tablets$(/l).")
                                        .crafting(OCBlocks.KEYBOARD)
                                        .text(
                                                "For a keyboard to work with a $(l:io/screen)screen$(/l) in the world, it has to be placed " +
                                                        "next to the $(l:io/screen)screen$(/l), facing that $(l:io/screen)screen$(/l), or placed " +
                                                        "directly on the $(l:io/screen)screen$(/l) (on top or on one of its sides). You can tell " +
                                                        "that a keyboard is \"connected\" to a $(l:io/screen)screen$(/l) if the " +
                                                        "$(l:io/screen)screen's$(/l) GUI opens up when using the keyboard."))
                        .entry(
                                "screen",
                                "Screen",
                                entry -> entry
                                        .icon(OCBlocks.SCREEN_0)
                                        .text("A screen is used in combination with a $(l:cards/graphics_card)graphics card$(/l), to allow " +
                                                "$(l:getting_started/computers)computers$(/l) to display text. Different screen tiers have " +
                                                "different capabilities, such as supporting different resolutions and color depths.")
                                        .tiers(
                                                tier("Tier 1", OCBlocks.SCREEN_0, "50x16, 1-bit color."),
                                                tier("Tier 2", OCBlocks.SCREEN_1,
                                                        "80x25, 4-bit color, and mouse input."),
                                                tier("Tier 3", OCBlocks.SCREEN_2,
                                                        "160x50, 8-bit color, mouse input, and more accurate hit positions if enabled."))
                                        .text(
                                                "Screens range from low-resolution, monochrome displays to high-resolution displays with up " +
                                                        "to 256 colors.$(br2)The available resolution and color depth depends on the lowest tier " +
                                                        "component. When using a $(l:cards/graphics_card)graphics card (tier 1)$(/l) with a " +
                                                        "$(l:io/screen)screen (tier 3)$(/l), only the tier 1 resolution and color depth is usable.")
                                        .text(
                                                "However, when using a tier 3 $(l:cards/graphics_card)graphics card$(/l) with a tier 1 " +
                                                        "screen, while resolution and color depth will still be limit to tier 1, the different " +
                                                        "operations on the $(l:cards/graphics_card)graphics card$(/l) will be faster than when using " +
                                                        "a tier 1 $(l:cards/graphics_card)graphics card$(/l).")
                                        .text(
                                                "Screens can be placed next to each other to form multi-block screens, as long as they are " +
                                                        "facing the same way. When placed facing up or down they must also be rotated the same way. " +
                                                        "Their orientation is indicated by an arrow overlay shown while holding a screen in hand.")
                                        .text(
                                                "The size of a screen has no impact on the available resolution, only its tier has. To " +
                                                        "control how adjacent screens connect, screens can also be dyed using any dye. Simply " +
                                                        "right-click the screen with a dye in hand. The dye will not be consumed, but screens will " +
                                                        "not retain this color when broken. Screens with different colors will not connect.")
                                        .text(
                                                "Screens with different tiers will never connect, even if they have the same " +
                                                        "color.$(br2)Tier 2 and tier 3 screens also support mouse input. Clicks can either be " +
                                                        "performed in a screen's GUI (which can only be opened if a $(l:io/keyboard)keyboard$(/l) is " +
                                                        "connected to the screen), or by using a screen while sneaking (empty-handed when in doubt).")
                                        .text(
                                                "The sneaking part is optional if the screen has no $(l:io/keyboard)keyboard$(/l). Note that " +
                                                        "whether the GUI opens when sneak- or normally activating a screen can be controlled using " +
                                                        "the component API that it exposes to connected " +
                                                        "$(l:getting_started/computers)computers$(/l). Tier 3 screens allow more accurate hit " +
                                                        "position detection, if enabled in their component.")
                                        .text(
                                                "This allows detecting whether the upper or lower half of a single character space was " +
                                                        "clicked, for example, which can be useful when using special Unicode characters to simulate " +
                                                        "higher resolutions."))
                        .entry(
                                "disk_drive",
                                "Disk Drive",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.DISK_DRIVE,
                                                "The disk drive can be used to read $(l:parts/floppy_disk)floppy disks$(/l) using a " +
                                                        "$(l:getting_started/computers)computer$(/l) connected to the disk drive. This is useful to " +
                                                        "get started, since the lower tier $(l:computers/case)computer cases$(/l) do not have a " +
                                                        "built-in floppy slot, and you'll need an operating system to boot up the " +
                                                        "$(l:getting_started/computers)computer$(/l).")
                                        .crafting(OCBlocks.DISK_DRIVE)
                                        .text(
                                                "An $(l:getting_started/openos)OpenOS$(/l) disk can be crafted using an empty " +
                                                        "$(l:parts/floppy_disk)floppy disk$(/l) and a " +
                                                        "$(l:getting_started/data_pad)Data Pad$(/l).$(br2)It can also be installed in " +
                                                        "$(l:computers/robot)robots$(/l) to allow inserting $(l:parts/floppy_disk)floppy disks$(/l) " +
                                                        "into the $(l:computers/robot)robot$(/l). This can be very useful since the only other way " +
                                                        "to transfer data to and from a robot is using networking - for example using " +
                                                        "$(l:cards/network_card)network cards$(/l).")
                                        .text(
                                                "$(l:parts/floppy_disk)Disks$(/l) can be inserted and removed without opening the disk " +
                                                        "drive's GUI by sneak-activating the disk drive (shift-right click) with the floppy disk " +
                                                        "in hand.")
                                        .page(
                                                new ManualPage.Text(
                                                        "ComputerCraft floppy disks work in disk drives too (and in any other " +
                                                                "floppy slot): computers see their files as a file system, labeled like in ComputerCraft.",
                                                        null,
                                                        null,
                                                        ModIntegration.COMPUTERCRAFT.getManualFlag())))
                        .entry(
                                "raid",
                                "Raid",
                                entry -> entry
                                        .spotlight(
                                                OCBlocks.RAID,
                                                "40 man instance. The raid block houses three $(l:parts/hard_disk_drive)hard drives$(/l) " +
                                                        "which will be combined into a single file system. This combined file system has the " +
                                                        "size of the sum of the capacities of the individual hard drives and is available to " +
                                                        "all $(l:getting_started/computers)computers$(/l) connected to the raid.")
                                        .crafting(OCBlocks.RAID)
                                        .text(
                                                "The raid only works (and shows up as a file system) when three " +
                                                        "$(l:parts/hard_disk_drive)hard drives$(/l) are present. The hard drives may differ in " +
                                                        "size.$(br2)Beware that adding a hard drive to the raid block will wipe it of its " +
                                                        "contents. Removing a single hard drive from a complete raid will wipe the entire raid. " +
                                                        "Adding the disk back in will $(o)not$() restore the old files; the raid will be " +
                                                        "re-initialized as an empty file system.")
                                        .text(
                                                "Breaking a raid block will retain its contents, so it can be safely relocated without " +
                                                        "losing any data.$(br2)A comparator next to it gives a full signal while all three " +
                                                        "drives are in.")));
    }
}
