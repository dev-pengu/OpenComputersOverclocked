package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.component.EEPROM;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class EEPROMItem extends Item implements CreativeTabVariants {

    private static final String BIOS = "/assets/" + Constants.MOD_ID + "/lua/bios.lua";

    public EEPROMItem(Properties properties) {
        super(properties);
    }

    /** A blank EEPROM, and one with the Lua BIOS. */
    @Override
    public List<ItemStack> creativeTabStacks() {
        return List.of(new ItemStack(this), luaBios());
    }

    /** An EEPROM with the Lua BIOS, which boots from the first file system with an init.lua. */
    public ItemStack luaBios() {
        ItemStack stack = new ItemStack(this);
        CompoundTag data = new CompoundTag();
        data.putString(EEPROM.TAG_LABEL, "EEPROM (Lua BIOS)");
        data.putByteArray(EEPROM.TAG_CODE, biosCode());
        data.putBoolean(EEPROM.TAG_READONLY, false);
        stack.getOrCreateTag().put(ItemTooltips.TAG_DATA, data);
        return stack;
    }

    private static byte[] biosCode() {
        try (InputStream input = EEPROMItem.class.getResourceAsStream(BIOS)) {
            if (input == null) {
                OpenComputers.log().error("The Lua BIOS ({}) is missing.", BIOS);
                return new byte[0];
            }
            byte[] code = input.readAllBytes();
            int size = ConfigModules.get(ComputerConfig.class).eepromSize;
            return code.length > size ? Arrays.copyOf(code, size) : code;
        } catch (IOException e) {
            OpenComputers.log().error("Failed reading the Lua BIOS.", e);
            return new byte[0];
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag data = ItemTooltips.dataTag(stack);
        if (data != null && data.contains(EEPROM.TAG_LABEL, Tag.TAG_STRING)) {
            return Component.literal(data.getString(EEPROM.TAG_LABEL));
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ItemTooltips.address(stack, tooltip);
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level,
                                      net.minecraft.core.BlockPos pos,
                                      net.minecraft.world.entity.player.Player player) {
        return level
                .getBlockEntity(pos) instanceof io.pengudev.opencomputers.common.blockentity.MicrocontrollerBlockEntity;
    }
}
