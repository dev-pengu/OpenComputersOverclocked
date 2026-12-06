repositories {
    mavenLocal()
    mavenCentral()

    maven { // JEI
        name = "Jared's Maven"
        url = uri("https://maven.blamejared.com/")
    }

    maven { // JEI mirror, AE2
        name = "ModMaven"
        url = uri("https://modmaven.dev")
    }

    maven { // LDLib, Shimmer
        name = "FirstDarkDev Maven"
        url = uri("https://maven.firstdarkdev.xyz/snapshots")
    }

    exclusiveContent { // FTB mods
        forRepository { maven { url = uri("https://maven.ftb.dev/releases") } }
        filter { includeGroup("dev.ftb.mods") }
    }
    exclusiveContent { // TOP
        forRepository { maven { url = uri("https://maven.k-4u.nl") } }
        filter { includeGroup("mcjty.theoneprobe") }
    }
    exclusiveContent { // Modrinth Maven
        forRepository { maven { url = uri("https://api.modrinth.com/maven") } }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent { // Curseforge Maven
        forRepository { maven { url = uri("https://cursemaven.com") } }
        filter { includeGroup("curse.maven") }
    }
    exclusiveContent { // SquidDev - CC: Tweaked
        forRepository { maven { url = uri("https://maven.squiddev.cc") } }
        filter { includeGroup("cc.tweaked") }
    }
    exclusiveContent { // terraformers - EMI
        forRepository { maven { url = uri("https://maven.terraformersmc.com/releases/") } }
        filter { includeGroup("dev.emi") }
    }
    exclusiveContent { // shedaniel - REI, architectury, cloth-config
        forRepository { maven { url = uri("https://maven.shedaniel.me/") } }
        filter {
            includeGroupAndSubgroups("me.shedaniel")
            includeGroup("dev.architectury")
        }
    }
    exclusiveContent { // tterrag - registrate
        forRepository { maven { url = uri("https://maven.tterrag.com/") } }
        filter { includeGroup("com.tterrag.registrate") }
    }
    exclusiveContent { // Create, and its Ponder (with Catnip) and Flywheel
        forRepository { maven { url = uri("https://maven.createmod.net") } }
        filter {
            includeGroup("com.simibubi.create")
            includeGroup("net.createmod.ponder")
            includeGroup("dev.engine-room.flywheel")
        }
    }
    exclusiveContent { // GregTech CEu Modern
        forRepository { maven { url = uri("https://maven.gtceu.com") } }
        filter { includeGroup("com.gregtechceu.gtceu") }
    }
    exclusiveContent { // Tinkers' Construct and Mantle
        forRepository { maven { url = uri("https://dvs1.progwml6.com/files/maven/") } }
        filter { includeGroupAndSubgroups("slimeknights") }
    }
    exclusiveContent { // Curios
        forRepository { maven { url = uri("https://maven.theillusivec4.top/") } }
        filter { includeGroup("top.theillusivec4.curios") }
    }
    exclusiveContent { // KotlinForForge
        forRepository { maven { url = uri("https://thedarkcolour.github.io/KotlinForForge/") } }
        filter { includeGroup("thedarkcolour") }
    }
    exclusiveContent { // OpenComputers' repackaged Lua libraries (LuaJ, JNLua + natives), mirrored by an OC maintainer
        // since maven.cil.li went away. Pinned by SHA-256 in dependencies.gradle.kts (verifyLuaLibraries).
        forRepository {
            ivy {
                name = "OpenComputers Lua libraries"
                url = uri("https://asie.pl/javadeps/")
                patternLayout { artifact("[module]-[revision](-[classifier]).[ext]") }
                metadataSources { artifact() }
            }
        }
        filter { includeGroup("li.cil.oc.lua") }
    }

    maven {
        name = "Team Resourceful Maven"
        url = uri("https://maven.teamresourceful.com/repository/maven-public/")
    }
}
