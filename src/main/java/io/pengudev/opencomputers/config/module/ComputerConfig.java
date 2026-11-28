package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_computer",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/computer")
public class ComputerConfig {

    @Configurable
    @Configurable.Comment({
            "The overall number of threads to use to drive computers. Whenever a computer should run, for example",
            "because a signal should be processed or some sleep timer expired, it is queued for execution by a worker",
            "thread. The more worker threads, the less likely computers block each other from running, but the higher",
            "the host system's load may become. Takes effect after a restart."
    })
    @Configurable.Range(min = 1, max = 64)
    public int threads = 4;

    @Configurable
    @Configurable.Comment({
            "The time in seconds to wait after a computer has been restored before it continues to run. This allows the",
            "world around the computer to settle, avoiding issues such as components in neighboring chunks being",
            "removed and then re-connected."
    })
    @Configurable.DecimalRange(min = 0.05, max = 60)
    public double startupDelay = 0.25;

    @Configurable
    @Configurable.Comment({
            "The time in milliseconds that scheduled computers are forced to wait before executing more code. This",
            "avoids computers 'busy idling', leading to artificially high CPU load. It should never exceed 50 (a",
            "single tick)."
    })
    @Configurable.Range(min = 0, max = 1000)
    public int executionDelay = 12;

    @Configurable
    @Configurable.Comment({
            "The maximum number of signals a computer queues before dropping new ones."
    })
    @Configurable.Range(min = 256, max = Integer.MAX_VALUE)
    public int maxSignalQueueSize = 256;

    @Configurable
    @Configurable.Comment({
            "Whether computers can be owned by players. Users registered on a computer (computer.addUser) are the only",
            "ones who can interact with it, e.g. open its interface or break it. If false, all computers are usable by",
            "all players. Operators are always treated as users of every computer."
    })
    public boolean canComputersBeOwned = true;

    @Configurable
    @Configurable.Comment({
            "The maximum number of users that can be registered with a single computer."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxUsers = 16;

    @Configurable
    @Configurable.Comment({ "The maximum length of user names registered with computers." })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxUsernameLength = 32;

    @Configurable
    @Configurable.Comment({
            "Whether to delete all contents in the /tmp file system when performing a 'soft' reboot (i.e. via",
            "computer.shutdown(true)). The tmpfs is always erased when the computer is powered off completely, even if",
            "it crashed."
    })
    public boolean eraseTmpOnReboot = false;

    @Configurable
    @Configurable.Comment({
            "Whether to pass along the name of the user that caused an input signal to the computer (mouse and",
            "keyboard signals). If you feel this breaks the game's immersion, disable it."
    })
    public boolean inputUsername = true;

    @Configurable
    @Configurable.Comment({
            "The maximum width of multi-block screens, in blocks."
    })
    @Configurable.Range(min = 1, max = 32)
    public int maxScreenWidth = 8;

    @Configurable
    @Configurable.Comment({
            "The maximum height of multi-block screens, in blocks."
    })
    @Configurable.Range(min = 1, max = 32)
    public int maxScreenHeight = 6;

    @Configurable
    @Configurable.Comment({
            "The size of data passed to data card callbacks above which the calling computer is paused for",
            "dataCardTimeout seconds, in bytes."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int dataCardSoftLimit = 8192;

    @Configurable
    @Configurable.Comment({
            "The maximum size of data passed to data card callbacks, in bytes. Calls with more data fail."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int dataCardHardLimit = 1048576;

    @Configurable
    @Configurable.Comment({
            "The time in seconds to pause a computer passing more than dataCardSoftLimit bytes to a data card."
    })
    @Configurable.DecimalRange(min = 0, max = 60)
    public double dataCardTimeout = 1.0;

    @Configurable
    @Configurable.Comment({
            "The time in seconds a computer pauses after changing a redstone output, e.g. with a redstone card.",
            "Lowering this can have a very negative impact on server TPS, so beware."
    })
    @Configurable.DecimalRange(min = 0, max = 10)
    public double redstoneDelay = 0.1;

    @Configurable
    @Configurable.Comment({
            "The maximum size of the byte array that can be stored on EEPROMs as executable data."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int eepromSize = 4096;

    @Configurable
    @Configurable.Comment({
            "The maximum size of the byte array that can be stored on EEPROMs as configuration data."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int eepromDataSize = 256;

    @Configurable
    @Configurable.Comment({
            "The number of components the different CPU tiers support: tier 1, 2, 3 and creative."
    })
    @Configurable.FixedSize
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int[] cpuComponentCount = { 8, 12, 16, 1024 };

    @Configurable
    @Configurable.Comment({
            "The call budgets provided by the three tiers of CPU and memory. Higher budgets mean that more direct",
            "calls can be performed per tick. Raise this to increase the 'speed' of computers at the cost of higher",
            "real CPU time; lower it to reduce the load computers put on the server, at the cost of slower computers."
    })
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double[] callBudgets = { 0.5, 1.0, 1.5 };

    /** The number of components a CPU of the tier supports, clamped to the configured tiers. */
    public int cpuComponentCount(int tier) {
        return cpuComponentCount[Math.max(0, Math.min(cpuComponentCount.length - 1, tier))];
    }

    @Configurable
    @Configurable.Comment({
            "The range, in blocks, in which the Geolyzer can scan blocks. Note that it uses the maximum-distance,",
            "not the euclidean one, i.e. it can scan in a cube surrounding it with twice this value as its edge length."
    })
    @Configurable.Range(min = 0, max = 256)
    public int geolyzerRange = 32;

    @Configurable
    @Configurable.Comment({
            "Controls how noisy results from the Geolyzer are. This is the maximum deviation from the original value",
            "at the maximum vertical distance from the geolyzer. Noise increases linearly with the vertical distance",
            "to the Geolyzer. So yes, on the same height, the returned value are of equal 'quality', regardless of",
            "the real distance. This is a performance trade-off."
    })
    @Configurable.DecimalRange(min = 0, max = 100)
    public double geolyzerNoise = 2;

    @Configurable
    @Configurable.Comment({
            "Transposer fluid transfer rate specified in millibuckets per second. While the transposer can transfer",
            "an unlimited amount in a single operation, it will block the computer for a duration matching the",
            "limit set in this config option."
    })
    @Configurable.Range(min = 1, max = 1000000)
    public int transposerFluidTransferRate = 4000;

    public enum DebugCardAccess {
        ALLOW,
        DENY,
        WHITELIST
    }

    @Configurable
    @Configurable.Comment({
            "Enable debug card functionality. This may also be of use for custom maps, so it is enabled by default.",
            "If you run a server where people may cheat in items but should not have op/admin-like rights, you may",
            "want to set this to DENY. Set this to WHITELIST if you want to enable whitelisting of debug card users",
            "(managed by the command /oc_debugWhitelist). This will *not* remove the card, it will just make all",
            "functions it provides error out."
    })
    public DebugCardAccess debugCardAccess = DebugCardAccess.ALLOW;

    @Configurable
    @Configurable.Comment({
            "Items that can't be used as the base of a device in the assembler, by their ids, e.g.",
            "\"minecraft:stone\". Useful to prevent assembling things that shouldn't be."
    })
    public String[] assemblerBlacklist = {};

    @Configurable
    @Configurable.Comment({
            "By default the disassembler only takes apart items from OpenComputers itself. Set this to true to let",
            "it take apart any item that has a crafting recipe, from any mod."
    })
    public boolean disassembleAllTheThings = false;

    @Configurable
    @Configurable.Comment({
            "The probability that an item breaks when disassembled. This applies *per extracted item*: if an item",
            "was crafted from three other items, each of those three has this chance of breaking."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double disassemblerBreakChance = 0.05;

    @Configurable
    @Configurable.Comment({
            "Items, by their ids, that the disassembler ignores recipes with: recipes that have one of them as an",
            "ingredient aren't used to take an item apart."
    })
    public String[] disassemblerInputBlacklist = { "minecraft:fire" };

    @Configurable
    @Configurable.Comment("Whether to allow loot disk cycling by crafting them with a wrench.")
    public boolean lootRecrafting = true;

    @Configurable
    @Configurable.Comment({
            "Dimensions in which chunkloader upgrades may not load chunks, by their ids, e.g.",
            "\"minecraft:the_nether\"."
    })
    public String[] chunkloaderDimensionBlacklist = {};

    @Configurable
    @Configurable.Comment({
            "If not empty, the only dimensions in which chunkloader upgrades may load chunks, by their ids, e.g.",
            "\"minecraft:overworld\". Applied before the blacklist."
    })
    public String[] chunkloaderDimensionWhitelist = {};

    /** The call budget for the tier, clamped to the configured tiers. */
    public double callBudget(int tier) {
        return callBudgets[Math.max(0, Math.min(callBudgets.length - 1, tier))];
    }

    @Configurable
    @Configurable.Comment({
            "The video memory of the three tiers of graphics cards, as multiples of their maximum resolution. For",
            "example, a tier 2 graphics card with 2 can allocate buffers with up to 80*25*2 characters in total."
    })
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = 64)
    public double[] vramSizes = { 1, 2, 3 };

    @Configurable
    @Configurable.Comment({
            "The call budget cost of copying video memory to a screen (bitblt), which can cause a lot of network",
            "traffic. The cost for tier N is bitbltCost * 2^N. Increase this to throttle bitblt more."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double bitbltCost = 0.5;

    /** The video memory multiplier of the tier, clamped to the configured tiers. */
    public double vramSize(int tier) {
        return vramSizes[Math.max(0, Math.min(vramSizes.length - 1, tier))];
    }
}
