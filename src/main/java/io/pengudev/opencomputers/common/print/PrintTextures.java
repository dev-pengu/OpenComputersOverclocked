package io.pengudev.opencomputers.common.print;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

/**
 * Texture names in prints, as computers pass them to {@code addShape}: a block atlas texture, with or without the
 * namespace (minecraft by default) and {@code block/} folder, so {@code stone}, {@code minecraft:stone} and
 * {@code minecraft:block/stone} are the same.
 */
public final class PrintTextures {

    private PrintTextures() {}

    public static @Nullable ResourceLocation resolve(String name) {
        if (name.isEmpty()) {
            return null;
        }
        String namespace = "minecraft";
        String path = name;
        int colon = name.indexOf(':');
        if (colon >= 0) {
            namespace = name.substring(0, colon);
            path = name.substring(colon + 1);
        }
        if (!path.contains("/")) {
            path = "block/" + path;
        }
        return ResourceLocation.tryBuild(namespace.toLowerCase(java.util.Locale.ROOT),
                path.toLowerCase(java.util.Locale.ROOT));
    }

    public static String shortName(ResourceLocation texture) {
        String path = texture.getPath();
        boolean block = path.startsWith("block/") && path.indexOf('/', "block/".length()) < 0;
        String shortPath = block ? path.substring("block/".length()) : path;
        return "minecraft".equals(texture.getNamespace()) ? shortPath : texture.getNamespace() + ":" + shortPath;
    }
}
