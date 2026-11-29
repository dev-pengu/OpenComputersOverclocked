package io.pengudev.opencomputers.common.manual.content;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.world.item.DyeColor;

/** The manual's nanomachines, what gets rid of them, and chamelium. */
public final class OtherPages {

    private OtherPages() {}

    public static void define(ManualContentBuilder book) {
        book.category("other", "Other", category -> category
                .description("Everything else.")
                .icon(OCItems.NANOMACHINES)
                .entry("nanomachines", "Nanomachines", entry -> entry
                        .spotlight(OCItems.NANOMACHINES,
                                "These little guys interface with your nervous system to make you harder, better, faster, " +
                                        "stronger, or kill you. Sometimes both at the same time!")
                        .crafting(OCItems.NANOMACHINES)
                        .text("Put simply, nanomachines provide a power driven system for applying buffs (and debuffs) to " +
                                "the player they reside in. To \"install\" nanomachines, eat them!$(br2)Once injected, a new " +
                                "power indicator in your HUD will indicate how much energy your nanomachines have left to " +
                                "work with.")
                        .text("You can recharge them by standing near a $(l:power/charger)charger$(/l), or on the go with " +
                                "a $(l:power/pocket_generator)pocket generator$(/l) in your inventory. Powah's player " +
                                "transmitter charges them directly, too. The more use you make of the nanomachines, the more " +
                                "energy they'll consume.")
                        .text("Nanomachines provide a certain number of \"inputs\" that can be triggered, causing many " +
                                "different effects on the player, ranging from visual effects such as particles spawning " +
                                "near the player, to select potion effects and some more rare and special behaviors!")
                        .text("Which input triggers what effect depends on the current configuration of the nanomachines, " +
                                "the actual \"connections\" being random per configuration. This means you'll have to try " +
                                "enabling different inputs to see what they do.")
                        .text("If you're unhappy with a configuration, you can always reconfigure your nanomachines by " +
                                "injecting a new batch (just eat some more). To completely get rid of the nanomachines in " +
                                "you, consider drinking some $(l:other/grog)grog$(/l). Beware that enabling too many inputs " +
                                "at a time has severe negative effects on you!")
                        .text("By default, the nanomachines will be on standby. You'll need to control them using wireless " +
                                "messages, so carrying a $(l:computers/tablet)tablet$(/l) with a " +
                                "$(l:cards/wireless_network_card)wireless network card$(/l) is strongly recommended. " +
                                "Nanomachines will only react to wireless signals emitted by devices no further than four " +
                                "blocks away, but they will react to messages on any port, and from any device!")
                        .text("Their responses reach wireless network cards within that distance, too.$(br2)Nanomachines " +
                                "react to a simple, proprietary protocol: each packet must consist of multiple parts, the " +
                                "first of which is the \"header\" and must equal the string $(#0a6e6e)nanomachines$(). The " +
                                "second part must be the command name.")
                        .text("Additional parts are parameters for the command. The following commands are available, " +
                                "formatted as $(#0a6e6e)commandName(arg1, " +
                                "...)$():$(br2)$(li)$(#0a6e6e)setResponsePort(port:number)$() - Set the port nanomachines " +
                                "should send response messages to, for commands that have a response.")
                        .text("$(li)$(#0a6e6e)getPowerState()$() - Request the currently stored and maximum stored energy " +
                                "of the nanomachines.$(li)$(#0a6e6e)getHealth()$() - Request the player's health " +
                                "state.$(li)$(#0a6e6e)getHunger()$() - Request the player's hunger " +
                                "state.$(li)$(#0a6e6e)getAge()$() - Request the player's age in seconds.")
                        .text("$(li)$(#0a6e6e)getName()$() - Request the player's display " +
                                "name.$(li)$(#0a6e6e)getExperience()$() - Request the player's experience " +
                                "level.$(li)$(#0a6e6e)getTotalInputCount()$() - Request the total number of available " +
                                "inputs.$(li)$(#0a6e6e)getSafeActiveInputs()$() - Request the number of $(o)safe$() active " +
                                "inputs.")
                        .text("$(li)$(#0a6e6e)getMaxActiveInputs()$() - Request the number of $(o)maximum$() active " +
                                "inputs.$(li)$(#0a6e6e)getInput(index:number)$() - Request the current state of the input " +
                                "with the specified index.$(li)$(#0a6e6e)setInput(index:number, value:boolean)$() - Set the " +
                                "state of the input with the specified index to the specified value.")
                        .text("$(li)$(#0a6e6e)getActiveEffects()$() - Request a list of active effects. Note that some " +
                                "effects may not show up in this list.$(li)$(#0a6e6e)saveConfiguration()$() - Requires a set " +
                                "of nanomachines in the players inventory, will store the current configuration to " +
                                "it.$(br2)For example, in OpenOS:")
                        .text("$(li)$(#0a6e6e)component.modem.broadcast(1, \"nanomachines\", \"setInput\", 1, true)$() " +
                                "will enable the first input.$(li)$(#0a6e6e)component.modem.broadcast(1, \"nanomachines\", " +
                                "\"getHealth\")$() will get the player's health info."))
                .entry("grog", "Grog", entry -> entry
                        .spotlight(OCItems.ACID,
                                "This tasty [citation needed] concoction can be consumed if you ever feel the need for " +
                                        "some... fun. Or ruining your digestive tract. Or both. It can also serve as ingredient in " +
                                        "other, more useful items.")
                        .crafting(OCItems.ACID)
                        .text("One of the main uses, however, is to remove $(l:other/nanomachines)nanomachines$(/l) from " +
                                "your system, if you no longer want them in you. Drinking this is the only way of getting " +
                                "rid of them!"))
                .entry("hover_boots", "Hover Boots", entry -> entry
                        .spotlight(OCItems.HOVER_BOOTS,
                                "If you can't be bothered to program $(l:computers/drone)drones$(/l), here's an alternative " +
                                        "use for them: stepping stones! Or glorified inline skates. Something like that.")
                        .crafting(OCItems.HOVER_BOOTS)
                        .text("As long as they have power, these boots let you jump higher, and absorb some of the shock " +
                                "when landing after a particularly high jump: they let you jump up to four blocks high and " +
                                "cut the impact of falls down to a third.$(br2)Being in kind of a hovering state anyway, they " +
                                "also let you walk up steps of up to one block, which costs a little energy as you walk. While they " +
                                "have power, they also keep you from sinking into powder snow, or freezing in it, like " +
                                "leather boots.")
                        .text("Sneak to switch them off. When they run out of power they get rather heavy, slowing you " +
                                "down, and taking damage drains their power instead of wearing them down.$(br2)Recharge them " +
                                "in a $(l:power/charger)charger$(/l), or with any other mod's RF charger.")
                        .text("You can change the color of their lights by crafting them with any dye. Akin to leather " +
                                "armor, multiple dyes can be applied at once or in succession to create a large variety of " +
                                "colors. Wash the dye off by crafting them with a water bucket, or using them on a water " +
                                "cauldron."))
                .entry("chamelium", "Chamelium", entry -> entry
                        .spotlight(OCItems.CHAMELIUM,
                                "From Chameleon, in case you were wondering. Chamelium is a shape-shifting material. On " +
                                        "its own, it is featureless and therefore very useful for creating simple, plain and " +
                                        "monochrome areas. It's what $(l:printing/printer)3D printers$(/l) print with, " +
                                        "and goes into $(l:other/nanomachines)nanomachines$(/l) and the " +
                                        "$(l:upgrades/mfu)MFU$(/l), and can be combined into " +
                                        "$(l:other/chamelium_block)blocks of chamelium$(/l).")
                        .crafting(ManualPage.recipe(OCItems.CHAMELIUM), Constants.resource("chamelium_from_block"),
                                null)
                        .text("As the tooltip says, eating it can cause adverse side-effects, so consume with care. Or " +
                                "better yet, don't."))
                .entry("chamelium_block", "Block of Chamelium", entry -> {
                    entry.spotlight(OCBlocks.CHAMELIUM_BLOCKS.get(DyeColor.WHITE),
                            "So... blank. A few pieces of $(l:other/chamelium)chamelium$(/l) can be combined to " +
                                    "provide a monochrome block for decorative purposes. Chamelium blocks can be dyed with " +
                                    "any of the 16 Minecraft colors, and broken back down into chamelium.");
                    OCBlocks.CHAMELIUM_BLOCKS.values().forEach(block -> entry.mapping(block, 0));
                    entry.crafting(ManualPage.recipe(OCBlocks.CHAMELIUM_BLOCKS.get(DyeColor.BLACK)),
                            Constants.resource("dye_white_chamelium_block"), null);
                }));
    }
}
