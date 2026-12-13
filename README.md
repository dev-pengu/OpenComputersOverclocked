![Welcome to OpenComputers: Overclocked](banner.png)

OpenComputers: Overclocked is a port and continuation of the original [OpenComputers](https://github.com/MightyPirates/OpenComputers)
for 1.7.10. It adds programmable computers and robots to the game. The built-in computer
implementation uses Lua 5.2 and is fully persistent. This means programs will continue to run
across reloads. For more information, see the in-game wiki on the DataPad or join the development
[discord](https://discord.gg/bRBsXf74Rx). There is also a discord join link in the DataPad.

A few useful links:
* [Downloads][releases]
* [Bug Tracker][issues]
* [In-game Wiki][ingame wiki]
* [In-game API Reference][ingame api]

### Experimental Builds
You can find experimental builds [on the build server][github-actions]. Expect these to be generally 
more unstable than builds marked as releases. Use these **at your own risk**, but - when using the 
latest one - please *do* report bugs you encounter using them. Thanks!

## License / Modpack Use
This Mod is [licensed under the **MIT license**](LICENSE.txt). All **assets are public domain**, 
unless otherwise stated; all are free to be distributed as long as the license / source credits are 
kept. This means you can use this mod in any mod pack **as you please**. If you want to tell me 
about your use, feel free to. I am always happy to hear about people using my work.

## Contributing
### Assets and Localizations
1. **Translations**
Adding translations are always appreciated by myself and players that use other languages. If you
do want to contribute a localization file, base the localization off of the current english
localization in case any keys have changed. If you add a new language, please add it to the 
pack.mcmeta file, and keep it sorted alphabetically.
2. **Textures**
If you would like to contribute better textures for certain blocks, feel free to add a pull-request
to do so, including a screenshot of the texture in game. If you want to contribute *alternative* 
textures, make it a resource pack.
3. **Documentation**
If you would like to help with adding content to the in-game wiki, raise a pull-request to do so.
Or if you don't know how but have a request or an idea for content to add, open up an issue or drop
by the discord and I'll add it when I get a chance.
4. **Robot Names**
Robots get a random name when placed (unless set with an anvil). The list the names are chose from 
[can be found here][robot names]. Feel free to pull request additional names! *However*: since the 
list has grown to a considerable length already, here are the two basic criteria for new names: it 
must either be a real or fictional robot, or an AI that at least *appears* to be self-aware.

### Bug fixes, features, and scripts
1. **Bugs**
If you found a bug, report it in the [issue tracker][issues], after checking that it has not already
been reported. There is also an in-game report feature in the DataPad. If you think you can fix it,
feel free to raise a pull request. I'll work with you to get it merged in.
2. **Features**
If you'd like to propose a new feature, visit the discord and post in the `feature-requests`
channel or open an GitHub issue and be as descriptive as possible. If you would like to contribute
code that adds new features, you will need to discuss the feature with me first. The issue tracker
or discord are ok places to do this. If you just open a feature pull-request without talking to me
first, the pull request will be denied. If you want to join the dev team as a contributor, reach out
in the discord and we can talk.
3. **Scripts / Programs**
OpenComputers: Overclocked generates floppy disks in dungeon chests that can contain data from a 
selection of 'loot' directories. For example, OPPM (Open Programs Package Manager) is a program
that can be found on these loot disks. If you would like to contribute a program that can be found
this way, please have a look at the [loot readme][loot], which explains how to add custom loot
programs. Simply add a pull request for it.
4. **Drivers**
If you wish to contribute a driver for blocks from other mods, have a look at the [integration][integration]
package to get an idea of how to structure modules and read the readme in that package for more
information. You can also create an addon if you would rather go that route.
5. **OPPM**
If you would like to contribute scripts to the package manager, see the README in [oppm][oppm] for
how to register your repo and scripts and open a pr there.

#### Pull requests
The following are a few quick guidelines on pull requests.
- Make sure your code is formatted properly with `./gradlew spotlessApply`
- Make sure it builds and works
- Try to keep your changes as minimal as possible
- When adding mod dependencies, keep them *weak*, i.e. make sure OCO still works without the mod.
- [Squash](http://gitready.com/advanced/2009/02/10/squashing-commits-with-rebase.html) your commits!

Any code you contribute will fall under OCO's licence.

## Extending
### In you own mod
To use the [API][api] in your own mod, either get the API JAR from the [build server][github-actions],
or if you're using [Gradle](http://gradle.org/), add a dependency to the maven repo: 
```kotlin
repositories {
    maven("https://maven.pengudev.io")
}

dependencies {
    // the API, to compile against
    compileOnly("io.pengudev.opencomputers:oc_overclocked-1.20.1-api:1.0.0")
    // the full mod, to run it in your dev environment (ModDevGradle Legacy; with ForgeGradle use fg.deobf)
    modRuntimeOnly("io.pengudev.opencomputers:oc_overclocked-1.20.1:1.0.0")
}
```
The API is versioned separately from the mod (semantic versioning, the major version only changes on
breaking changes). Adjust the version numbers accordingly to the version needed.

### OpenComputers
To build locally you need a **JDK 17** installed. Gradle will not download one for you
(`org.gradle.java.installations.auto-download=false`), so point `JAVA_HOME` or IntelliJ's Gradle JVM
at it. The Gradle daemon is configured with a 6 GB heap and the dev clients with 4 GB, so 8 GB of RAM
or more is recommended. Every dependency comes from Maven and the generated resources are committed,
so nothing has to be set up beforehand.

Clone the repository, then in it run:
```sh
./gradlew build                # compile, run unit tests, and build the jar into build/libs
./gradlew runClient            # start a dev client ("Client 1")
```
The first run downloads and decompiles Minecraft, which takes a while.

**IntelliJ IDEA:** open the folder (or `build.gradle.kts`) as a Gradle project and let it sync.
The run configurations listed below are generated for you. If you change run settings in
`buildSrc/src/main/kotlin/oco.moddevgradle.gradle.kts`, reload Gradle or run
`./gradlew prepare<Run>Run` (e.g. `prepareClientRun`) so the IDE picks them up.

| Gradle task              | IDE name        | What it does                                                                       |
|--------------------------|-----------------|------------------------------------------------------------------------------------|
| `runClient`              | Client 1        | Client with all integrated mods, in `run/`                                         |
| `runClient2`             | Client 2        | Second client with a different username, for multiplayer testing                   |
| `runCleanClient`         | Clean Client    | Client with only TOP and EMI, in `run/clean`                                       |
| `runGregtechClient`      | GregTech Client | Clean Client + GregTech CEu Modern on the GREGTECH recipe set, in `run/gregtech`   |
| `runServer`              | Server          | Dedicated server in `run/server` (accept `run/server/eula.txt` after the first run) |
| `runGameTestServer`      | Game Tests      | Runs all game tests headless, then exits                                           |
| `runData`                | Data Generation | Regenerates `src/generated/resources` (recipes, models, loot tables, ...)          |

Other useful tasks:
- `./gradlew test` runs the unit tests only.
- `./gradlew spotlessApply` formats the code (required before a pull request).
- Run `./gradlew runData` after changing datagen providers and commit the output.

Each client run keeps its own game directory, so worlds from one run don't lose blocks from mods that
another run doesn't load.

[api]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/api
[github-actions]: https://github.com/dev-pengu/OpenComputersOverclocked/actions
[issues]: https://github.com/dev-pengu/OpenComputersOverclocked/issues?state=open
[localizations]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/resources/assets/oc_overclocked/lang
[loot]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/lootdisks
[manpages]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/lootdisks/openos/usr/man
[manual]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/java/io/pengudev/opencomputers/common/manual/content
[ingame wiki]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/java/io/pengudev/opencomputers/common/manual/content
[ingame api]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/java/io/pengudev/opencomputers/common/apidoc 
[oppm]: https://github.com/OpenProgramsModern/openprogramsmodern.github.io
[releases]: https://github.com/dev-pengu/OpenComputersOverclocked/releases
[robot names]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/resources/assets/oc_overclocked/robot.names
[integration]: https://github.com/dev-pengu/OpenComputersOverclocked/tree/main/src/main/java/io/pengudev/opencomputers/integration
