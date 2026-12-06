package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;
import org.jetbrains.annotations.Nullable;

@Config(
        id = Constants.MOD_ID + "_lua",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/lua")
public class LuaConfig {

    @Configurable
    @Configurable.Comment({
            "The time in seconds a program may run without yielding before it is forcibly aborted. This prevents",
            "badly written or malicious programs from blocking a worker thread."
    })
    @Configurable.DecimalRange(min = 0, max = 600)
    public double timeout = 5.0;

    @Configurable
    @Configurable.Comment({
            "Whether to allow loading precompiled bytecode via Lua's load function. Only enable this if you know what",
            "you're doing: malformed bytecode can crash the server."
    })
    public boolean allowBytecode = false;

    @Configurable
    @Configurable.Comment({
            "Whether to allow user defined __gc callbacks. These run when values are garbage collected, which can be at",
            "a bad time (e.g. while saving), so programs could use them to break the game."
    })
    public boolean allowGC = false;

    @Configurable
    @Configurable.Comment({
            "Whether to make the Lua 5.3 architecture available. If enabled, it can be selected by switching the CPU's",
            "architecture."
    })
    public boolean enableLua53 = true;

    @Configurable
    @Configurable.Comment({
            "Whether to make the Lua 5.4 architecture available. If enabled, it can be selected by switching the CPU's",
            "architecture."
    })
    public boolean enableLua54 = false;

    @Configurable
    @Configurable.Comment({
            "Whether Lua 5.3 is the default architecture of new CPUs (if available). Otherwise Lua 5.2 is."
    })
    public boolean defaultLua53 = true;

    @Configurable
    @Configurable.Comment({
            "How much more memory Lua states may use on 64-bit hosts, where values take more space. Computers see the",
            "same amount of memory either way."
    })
    @Configurable.DecimalRange(min = 1, max = 4)
    public double ramScaleFor64Bit = 1.8;

    @Configurable
    @Configurable.Comment({
            "The maximum amount of memory a single computer can have, in bytes, regardless of its memory modules."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxTotalRam = 64 * 1024 * 1024;

    @Configurable
    @Configurable.Comment({
            "Force the pure Java LuaJ architecture, even if the native libraries are available. LuaJ computers can't",
            "persist their state: they reboot when the world is loaded."
    })
    public boolean forceLuaJ = false;

    @Configurable
    @Configurable.Comment({
            "Register the LuaJ architecture even if the native libraries are available, so CPUs can switch to it."
    })
    public boolean registerLuaJArchitecture = false;

    @Configurable
    @Configurable.Comment({
            "Extract the native libraries to the system's temporary folder instead of a folder in the game directory.",
            "Some systems don't allow loading libraries from the temporary folder."
    })
    public boolean nativeInTmpDir = false;

    @Configurable
    @Configurable.Comment({
            "Force loading the native library for this platform (e.g. 'linux-x86_64') instead of detecting it."
    })
    public String forceNativeLibPlatform = "";

    @Configurable
    @Configurable.Comment({
            "A folder to look for custom native libraries in before using the built-in ones."
    })
    public String forceNativeLibPathFirst = "";

    @Configurable
    @Configurable.Comment({
            "Don't change the C locale of native Lua states to 'C'. Only change this if string formatting misbehaves."
    })
    public boolean disableLocaleChanging = false;

    @Configurable
    @Configurable.Comment({ "Debug: don't limit the memory of native Lua states." })
    public boolean disableMemoryLimit = false;

    @Configurable
    @Configurable.Comment({
            "Debug: don't persist the state of native Lua computers; they reboot when the world is loaded."
    })
    public boolean disablePersistence = false;

    @Configurable
    @Configurable.Comment({
            "Debug: don't allow passing userdata (Java values such as file handles) to Lua."
    })
    public boolean disableUserdata = false;

    @Configurable
    @Configurable.Comment({
            "Debug: log errors thrown by callbacks called from Lua, with their stack trace."
    })
    public boolean logCallbackErrors = false;

    @Configurable
    @Configurable.Comment({ "Debug: log the full error when a native library fails to load." })
    public boolean logFullNativeLibLoadErrors = false;

    @Configurable
    @Configurable.Comment({
            "Debug: include the path to values that can't be persisted in persistence errors. Slows down saving."
    })
    public boolean verbosePersistenceErrors = false;

    @Configurable
    @Configurable.Comment({
            "The sizes of the six levels of RAM, in kilobytes. While there are six levels of RAM, they still fall into",
            "the three tiers of items (level 1, 2 = tier 1, level 3, 4 = tier 2, level 5, 6 = tier 3)."
    })
    @Configurable.FixedSize
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int[] ramSizes = { 192, 256, 384, 512, 768, 1024 };

    /** {@link #forceNativeLibPlatform}, or null when unset. */
    public @Nullable String forcedNativeLibPlatform() {
        return unsetToNull(forceNativeLibPlatform);
    }

    /** {@link #forceNativeLibPathFirst}, or null when unset. */
    public @Nullable String forcedNativeLibPath() {
        return unsetToNull(forceNativeLibPathFirst);
    }

    /**
     * The config library saves an empty string as an empty YAML map ({@code {}}), which reads back as the string
     * "{}", so that counts as unset too.
     */
    private static @Nullable String unsetToNull(@Nullable String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() || trimmed.equals("{}") ? null : trimmed;
    }

    /** The size of memory of the level, in kilobytes, clamped to the configured levels. */
    public int ramSize(int level) {
        return ramSizes[Math.max(0, Math.min(ramSizes.length - 1, level))];
    }
}
