package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.blockentity.AssemblerBlockEntity;
import io.pengudev.opencomputers.common.registry.OCAssemblerTemplates;
import io.pengudev.opencomputers.common.registry.OCMenus;
import io.pengudev.opencomputers.common.registry.OCRegistries;

import io.pengudev.opencomputers.common.template.Template;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The assembler's slots. Which part slots there are, and what they take, comes
 * from the template the base part selects, on both sides.
 */
public class AssemblerMenu extends AbstractContainerMenu {

    public static final int BUTTON_START = 0;

    private final Container container;
    private final @Nullable AssemblerBlockEntity assembler;
    private final ContainerData data;

    public AssemblerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory,
                inventory.player.level()
                        .getBlockEntity(buffer.readBlockPos()) instanceof AssemblerBlockEntity assembler ? assembler :
                                null,
                new SimpleContainerData(3));
    }

    public AssemblerMenu(int id, Inventory inventory, AssemblerBlockEntity assembler) {
        this(OCMenus.ASSEMBLER.get(), id, inventory, assembler, new ContainerData() {

            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> assembler.isAssembling() ? 1 : 0;
                    case 1 -> (int) Math.round(assembler.progress() * 100);
                    default -> assembler.timeRemaining();
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 3;
            }
        });
    }

    private AssemblerMenu(@Nullable MenuType<?> type, int id, Inventory inventory,
                          @Nullable AssemblerBlockEntity assembler, ContainerData data) {
        super(type, id);
        this.assembler = assembler;
        this.container = assembler != null ? assembler : new SimpleContainer(Template.SIZE);
        this.data = data;
        int index = 0;
        addSlot(new PartSlot(index++, 12, 12));
        for (int i = 0; i < Template.CONTAINER_SLOTS; i++) {
            addSlot(new PartSlot(index++, 34 + i * 18, 70));
        }
        for (int i = 0; i < Template.UPGRADE_SLOTS; i++) {
            addSlot(new PartSlot(index++, 34 + (i % 3) * 18, 12 + (i / 3) * 18));
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new PartSlot(index++, 104, 12 + i * 18));
        }
        addSlot(new PartSlot(index++, 126, 12));
        for (int i = 0; i < 2; i++) {
            addSlot(new PartSlot(index++, 126, 30 + i * 18));
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new PartSlot(index++, 148, 12 + i * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 110 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 168));
        }
        addDataSlots(data);
    }

    public Container container() {
        return container;
    }

    public boolean isAssembling() {
        return data.get(0) != 0;
    }

    public double progress() {
        return data.get(1) / 100.0;
    }

    public int timeRemaining() {
        return data.get(2);
    }

    public Optional<Template> template() {
        return Optional.ofNullable(OCAssemblerTemplates.get(container.getItem(0)));
    }

    public Template.SlotSpec spec(int slot) {
        if (slot == 0) {
            return Template.SlotSpec.NONE;
        }
        return template().map(template -> Template.slot(template, slot))
                .orElse(Template.SlotSpec.NONE);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_START && assembler != null) {
            return assembler.start(player.getAbilities().instabuild);
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < Template.SIZE) {
            if (!moveItemStackTo(stack, Template.SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            for (int i = 0; i < Template.SIZE && !moved; i++) {
                Slot target = slots.get(i);
                if (!target.hasItem() && target.mayPlace(stack)) {
                    target.set(stack.split(1));
                    moved = true;
                }
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    public class PartSlot extends Slot {

        PartSlot(int index, int x, int y) {
            super(AssemblerMenu.this.container, index, x, y);
        }

        public Template.SlotSpec spec() {
            return AssemblerMenu.this.spec(getContainerSlot());
        }

        @Override
        public boolean isActive() {
            return getContainerSlot() == 0 || hasItem() || spec().isEnabled();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (isAssembling()) {
                return false;
            }
            if (getContainerSlot() == 0) {
              return OCAssemblerTemplates.get(stack) != null;
            }
            return spec().accepts(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isAssembling();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
