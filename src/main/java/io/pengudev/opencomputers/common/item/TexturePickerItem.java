package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.print.PrintTextures;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Shows the texture of the face of a block it's used on, as a name 3D printers take, in chat; click it to copy it.
 * The client looks it up from the block's model, so blocks drawn by special renderers may not have one.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TexturePickerItem extends Item {

    private static final String PREFIX = "chat." + Constants.MOD_ID + ".texture_picker.";
    public static final String TEXTURE_NAME = PREFIX + "texture_name";
    public static final String NO_TEXTURE = PREFIX + "no_texture";
    public static final String COPY = PREFIX + "copy";

    public static final List<String[]> ENGLISH = List.of(
            new String[] { TEXTURE_NAME, "Texture name is %s." },
            new String[] { NO_TEXTURE, "This block has no texture for that side." },
            new String[] { COPY, "Click to copy" });

    public static TextureLookup lookup = context -> null;

    @FunctionalInterface
    public interface TextureLookup {

        @Nullable
        ResourceLocation find(UseOnContext context);
    }

    public TexturePickerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide() && context.getPlayer() != null) {
            var texture = lookup.find(context);
            if (texture == null) {
                context.getPlayer().displayClientMessage(Component.translatable(NO_TEXTURE)
                        .withStyle(ChatFormatting.GRAY), false);
            } else {
                String name = PrintTextures.shortName(texture);
                Component value = Component.literal(name).withStyle(style -> style.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, name))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(COPY))));
                context.getPlayer().displayClientMessage(Component.translatable(TEXTURE_NAME, value)
                        .withStyle(ChatFormatting.GRAY), false);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }
}
