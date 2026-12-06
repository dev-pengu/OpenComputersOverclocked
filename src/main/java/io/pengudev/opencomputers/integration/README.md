# Integrations

This package holds everything that talks to other mods: drivers that turn their blocks into components,
converters that describe their items, redstone and wrench interop, probe overlays, recipe viewers and so on.
Each mod gets its own subpackage (`bloodmagic`, `appeng`, `computercraft`, ...).

Before starting on a new integration, talk to us first (an issue or the discord), as with any feature. If
you'd rather not wait, or the integration doesn't fit here, the same can be done from an addon through the
public API in `src/api`.

`bloodmagic` is a small, complete integration and a good one to copy from.

## The rules

1. **The other mod is always optional.** OpenComputers: Overclocked must load and work without it. Its
   classes may only be touched from code that runs after an `isEnabled()` / `isLoaded()` check (see below).
   Never reference them from a class that loads anyway: no fields, signatures, lambdas or static
   initializers in shared code that mention the other mod's types.
2. **Keep the other mod's classes in this package.** Code outside `integration` calls into a subpackage
   through its entry point (the `ContentIntegration` named in its `ModIntegration` entry, or a hook like
   `BundledRedstone`) and never imports the other mod directly.
3. **Prefer the other mod's API over its internals.** When you must use internals, isolate them in one
   class (like `computercraft/CCInternals`), so a version bump breaks in one place.
4. **Don't add a hard dependency.** No `mandatory=true` entry in `mods.toml`, and no `jarJar` of the other
   mod.

## Adding an integration step by step

### 1. Dependency

Add the mod to `gradle/forge.versions.toml` and reference it from `dependencies.gradle.kts`:

```kotlin
"modCompileOnly"(forge.examplemod)     // compile against it
"modLocalRuntime"(forge.examplemod)    // load it in Client 1, the server and the game tests
```

- Use the mod's own maven when it has one. Otherwise use Modrinth (`maven.modrinth:<slug>`, pinned by
  **version id**, not version number) or CurseMaven. Add any new repository to
  `buildSrc/src/main/kotlin/oco.repositories.gradle.kts` as an `exclusiveContent` block.
- Use `isTransitive = false` when the mod drags in things we don't want, and add what it really needs by
  hand.
- If the mod breaks the data run (e.g. client-only setup), use `modExtraLocalRuntime` +
  `modTestLocalRuntime` instead of `modLocalRuntime`, and leave a comment why.

### 2. `ModIntegration` entry

Every integration is an entry in [`ModIntegration`](ModIntegration.java). One that adds content (drivers,
converters, redstone, wrenches, event listeners) names its [`ContentIntegration`](ContentIntegration.java),
and is configurable:

```java
EXAMPLEMOD("examplemod", ModExampleMod::instance),
```

One that only displays information (probe overlays, recipe viewers) is always on and has no entry point:

```java
EXAMPLEVIEWER("exampleviewer"),
```

The full constructor, `(modId, configurable, additionalEnablementChecks, contentIntegration)`, covers the
rest: an always-on content integration like Powah's item charging (`false`), or one that builds on another
(ExtendedAE requires AE2).

Gate your code with:

- `ModIntegration.EXAMPLEMOD.isEnabled()`: loaded **and** turned on in the config (configurable entries).
- `ModIntegration.EXAMPLEMOD.isLoaded()`: loaded (always-on entries).
- `ModIntegration.EXAMPLEMOD.getModId()` instead of repeating the mod id as a string.

For the most part, this is handled with the `ContentIntegration` methods when they are called in 
`ModIntegration`. As long as you follow the previous design patterns, you should automatically be
covered.

### 3. Config option (configurable integrations)

In [`IntegrationConfig`](../config/module/IntegrationConfig.java):

1. Add a `public boolean enableExampleMod = true;` with a `@Configurable.Comment` saying what the
   integration does, in player terms.
2. Add the case to `IntegrationConfig.isEnabled(ModIntegration)`. If your integration builds on another
   one (like ExtendedAE on AE2), require both.

Integration-specific tuning options (like `tinkersDamageRateMultiplier`) go in the same class, next to the
toggle.

### 4. Code

Create `integration/examplemod/` with an entry point implementing `ContentIntegration`:

```java
/** Example Mod integration: adapters read its widgets, item tables show its gadgets. */
public final class ModExampleMod implements ContentIntegration<ModExampleMod> {

    private static ModExampleMod INSTANCE;

    private ModExampleMod() {}

    public static ModExampleMod instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModExampleMod();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        ExampleModComponentDocs.register();
        drivers.add(new DriverWidget());
        drivers.add(new ConverterGadget());
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.addListener(ModExampleMod::onRightClickBlock);
    }
}
```

`CommonProxy` calls both for every enabled entry, so there's nothing to add there:

- `registerDrivers` runs during common setup. `DriverRegistry` is locked at load complete, so drivers,
  converters and other hooks (`BundledRedstone`, `Wrenches`, ...) are registered here.
- `registerEvents` runs during mod construction. Registry and setup events go on `modBus`; gameplay events
  (block interaction, capabilities, our API events like `GeolyzerEvent`) go on `forgeBus`. Registering a
  gameplay event on the mod bus throws.

Client-only hooks go in the client event handlers, behind `ModIntegration.EXAMPLEMOD.isEnabled()`.

What you'll typically write:

| You want to...                             | Use                                                                                      |
|--------------------------------------------|------------------------------------------------------------------------------------------|
| make a block a component (via the adapter) | `DriverSidedBlockEntity` (or `DriverSidedBlock`) + an environment extending `integration/vanilla/ManagedBlockEntityEnvironment`, implementing `NamedBlock` |
| describe an item stack in item tables      | a `Converter` (return `null` for stacks that aren't yours)                               |
| add bundled redstone                       | a provider for `common/redstone/BundledRedstone`                                         |
| make a tool work as a wrench               | `common/tool/Wrenches`                                                                   |
| change how robots wear tools               | listen to `api/event/RobotToolDurabilityEvent`                                           |
| add geolyzer data                          | a `GeolyzerHandler` (see `integration/vanilla`)                                          |
| show info in Jade / TOP                    | the shared `integration/probe` layer, not the probe mods directly                        |
| show recipes in JEI / REI / EMI            | the shared `integration/recipeviewer` layer                                              |

Look at an existing integration doing the same thing before writing your own.

Component guidelines:

- **Driver names** (`preferredName`) are lower `snake_case`, describe the thing (`blood_altar`, not
  `bm_altar`), and must not clash with existing components.
- **Callback docs** use the format `function(arg:type[, opt:type]):returns -- Description.` A game test
  checks this.
- **Return values Lua can use**: numbers, strings, booleans, tables (maps/lists). Return `nil` + a
  reason for "not available" instead of throwing, and throw only for wrong arguments.
- **Don't be cheaty.** Read state freely, but think twice before letting computers change things players
  can't change by hand. Anything too strong should get its own config option, off by default.
- **Keep work on the server thread cheap.** Callbacks run often. Don't scan big networks or worlds per
  call without a limit.

### 5. Component API reference

Every class with `@Callback` methods must be documented in the Data Pad's API reference. Add an
`ExampleModComponentDocs` with a `group(...)` for the mod and one `add(...)` per component (summary, how to
obtain it, an example program), like `bloodmagic/BloodMagicComponentDocs`.

`ComponentDocGameTests` fails if a component is undocumented. Once the docs are complete (summary *and*
example for every component), add the group id to its `COMPLETE` set.

### 6. Manual

Add a page about the integration where players would look for it, usually in
`common/manual/content/ExtensionsPages` under the adapter. Pass `ModIntegration.EXAMPLEMOD.getManualFlag()`
so the page only shows when the integration is enabled. Mention every component name with `$(o)name$()`.

### 7. Translations

Never hardcode English in player-facing text (tooltips, chat messages, GUI strings). The language
files are generated, so don't edit `en_us.json` by hand:

1. Add an enum implementing [`IntegrationLocalization`](IntegrationLocalization.java) to your subpackage,
   with the English text per entry and an `oc.<integration>.<entry>` translation key. See
   `recipeviewer/RecipeViewerText`.
2. Add a loop over its values to `datagen/handlers/LangHandler`.
3. Run `./gradlew runData` and commit the generated files.

Use `MyText.ENTRY.text(...)` in code to get the translated component.

### 8. Game tests

Add `src/test/java/io/pengudev/opencomputers/integration/examplemod/ExampleModGameTests.java`. The tests run
against the real mod (it's on the test runtime via step 1), mainly so updating the mod catches API breaks
early. Cover at least:

- the driver is found for the block (`DriverRegistry.INSTANCE.driverFor(...)`),
- each callback returns what the block really holds,
- each converter's output for a typical stack.

Use the `empty` template and call callbacks directly on the environment. See `bloodmagic/BloodMagicGameTests`.
Run them with `./gradlew runGameTestServer`.

### 9. Before opening the pull request

- [ ] `./gradlew build` and `./gradlew runGameTestServer` pass
- [ ] The game starts **without** the other mod installed
- [ ] With the integration turned off in the config, nothing of it is active
- [ ] Tested in game with the mod installed
- [ ] `./gradlew spotlessApply`
- [ ] Mention the supported mod version range in the pull request

## Updating an integration

When bumping a mod's version, run the game tests first. They exist to catch API changes. If the mod moves
something internal, fix it in the one class that touches it (see rule 3).
