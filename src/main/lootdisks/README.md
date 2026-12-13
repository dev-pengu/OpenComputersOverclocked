# Loot Disks

Loot disks are read-only floppies with programs on them. They turn up in dungeon, desert pyramid, jungle
temple and stronghold library chests, and any loot disk can be crafted with a wrench to cycle to the next one.

Each folder here is one disk: its contents are exactly what the disk holds. You're invited to submit your
own programs as pull requests!

## Adding a disk

Say you have a program called `chat.lua`.

### 1. Add the files

Create a folder named after the disk's id (lowercase, `a-z0-9_`), and lay the files out like they should be
installed on the computer:

```
src/main/lootdisks/netchat/
├── .prop                 (optional, see below)
└── usr/
    ├── bin/chat.lua      programs
    ├── lib/chat.lua      libraries, for `require`
    └── man/chat          man page, for `man chat`
```

Using `usr/bin`, `usr/lib` and `usr/man` means the OpenOS `install` command copies the disk onto the
computer and everything is in the right place. Players can also run programs straight from the disk in
`/mnt/<address>/`.

File names may use any case: the build packs each folder into a zip (`data/oc_overclocked/loot_disks/<id>.zip`),
so they don't have to follow Minecraft's lowercase resource path rules. `.DS_Store` files are left out.

### 2. Register it

Add a line to `DISKS` in
[`LootDiskData`](../java/io/pengudev/opencomputers/datagen/LootDiskData.java):

```java
new Disk("netchat", "NetChat (Chat Client)", DyeColor.BLUE, 1),
```

| Field  | Meaning                                                                                                 |
|--------|---------------------------------------------------------------------------------------------------------|
| id     | the folder name                                                                                         |
| name   | the floppy's English name, shown as its item name (translatable through the lang files)               |
| color  | the floppy's color                                                                                      |
| weight | how often it's picked when a chest gets a loot disk, relative to the others. `0` keeps it out of chests: it's then only available through the creative tab, wrench cycling, or its own recipe |

Pick a free color if you can, so disks are easy to tell apart.

### 3. Generate the data

```sh
./gradlew runData
```

This writes the disk's registry entry, its name to the lang file, and the chest loot table to
`src/generated/resources`. Commit those files with your disk.

### 4. Test it

Start a client (`./gradlew runClient`), take the disk from the creative tab, put it in a disk drive and try
your program. In particular, test installing it with `install`, and that it works without other loot disks.

## Optional disk files

### `.prop`

Settings for OpenOS's `install` command, as a Lua table:

```lua
{label="NetChat", reboot=false}
```

| Key         | Effect                                                                         |
|-------------|--------------------------------------------------------------------------------|
| `label`     | the name `install` lists the disk under, and the label it gives the target    |
| `setlabel`  | label the target drive with `label`                                            |
| `setboot`   | make the target the computer's boot drive (for operating systems)              |
| `reboot`    | reboot after installing                                                        |
| `fromDir`   | install only this folder of the disk, e.g. `"/data/"`                          |
| `noclobber` | files not to overwrite when they already exist, e.g. `{"etc/rc.cfg"}`          |
| `ignore`    | hide the disk from `install`                                                   |

Most programs need at most `label`.

### `autorun.lua`

Runs when the disk is inserted, if the player has autorun enabled. It gets the disk's filesystem proxy as
its first argument. Keep it harmless and quick: it's best used to make the disk's programs runnable, like
`openloader/autorun.lua` adding the disk's `bin` folder to the shell path. Never install or change anything
without asking.

## What we're looking for

- **Works on a stock OpenOS** without other programs, or says clearly what it needs.
- **Has a man page** (`usr/man/<program>`) or prints usage with `-h`.
- **Plays fair**: no griefing tools, nothing that only works with a debug card or creative items, unless that's
  the point and it's clearly labelled.
- **Is your own**, or its license allows including it here. Put the license and credit at the top of the file.
- **Is reasonably small**: a disk is meant for one program or a small set of related ones.

Bigger or frequently updated programs are better off in OPPM (see the [OpenPrograms Modern](https://github.com/OpenProgramsModern/openprogramsmodern.github.io)
index). Fixes to existing disks are always welcome.

## Disks from datapacks

Modpacks and servers don't need to touch the mod: a datapack can add disks too. Put a definition at
`data/<namespace>/oc_overclocked/loot_disk/<id>.json`:

```json
{ "name": { "translate": "...", "fallback": "My Program" }, "color": "lime" }
```

and the files as a zip at `data/<namespace>/loot_disks/<id>.zip` (or point `"files"` to another zip). Disks
from datapacks don't show up in chests by themselves. To add them, override the
`oc_overclocked:chests/loot_disks` loot table (copy it from the mod jar first, to keep the built-in disks)
and add an entry per disk:

```json
{
  "type": "minecraft:item",
  "name": "oc_overclocked:floppy_disk",
  "weight": 1,
  "functions": [{ "function": "oc_overclocked:set_loot_disk", "disk": "mypack:netchat" }]
}
```
