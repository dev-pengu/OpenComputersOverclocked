package io.pengudev.opencomputers.common.tags;

import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.block.RobotAfterimageBlock;
import io.pengudev.opencomputers.common.registry.OCRegistration;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;

import com.tterrag.registrate.providers.RegistrateTagsProvider;

import static io.pengudev.opencomputers.common.recipe.CustomTags.RELOCATION_NOT_SUPPORTED;

public class BlockTagLoader {

    public static void init(RegistrateTagsProvider<Block> provider) {
        var tag = provider.addTag(RELOCATION_NOT_SUPPORTED);
        for (var entry : OCRegistration.REGISTRATE.getAll(Registries.BLOCK)) {
            Block block = entry.get();
            if (block instanceof EntityBlock && !(block instanceof PrintBlock) ||
                    block instanceof RobotAfterimageBlock) {
                tag.add(entry.getKey());
            }
        }
    }
}
