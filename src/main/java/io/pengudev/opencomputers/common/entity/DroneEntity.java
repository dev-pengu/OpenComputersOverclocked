package io.pengudev.opencomputers.common.entity;

import io.pengudev.opencomputers.api.driver.item.Inventory;
import io.pengudev.opencomputers.api.internal.Drone;
import io.pengudev.opencomputers.api.internal.MultiTank;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.common.agent.AgentPlayer;
import io.pengudev.opencomputers.common.agent.BlockBreaking;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.item.data.DroneData;
import io.pengudev.opencomputers.common.menu.DroneMenu;
import io.pengudev.opencomputers.common.registry.OCEntities;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.DroneComponent;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A drone: a small flying computer. It flies towards its target position, which its program moves with the
 * {@code drone} component, and falls when it isn't running. Its computer is in a network of its own with its
 * components and its {@code drone} component, which holds its energy. Its components are fixed when it's assembled;
 * its inventory has up to 8 slots, 1 for each 4 slots of inventory upgrades.
 * <p>
 * What clients need to draw it and show its GUI is synced as entity data: whether it's running, its target, energy,
 * status text, light color, selected slot and inventory size.
 */
public class DroneEntity extends Entity implements Drone, AgentHost, Analyzable {

    public static final float GRAVITY = 0.05f;
    public static final float DRAG = 0.8f;
    public static final float MAX_ACCELERATION = 0.1f;
    public static final float MAX_VELOCITY = 0.4f;
    public static final int MAX_INVENTORY = 8;
    public static final int DEFAULT_LIGHT_COLOR = 0x66DD55;

    private static final EntityDataAccessor<Boolean> RUNNING = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> TARGET = define(EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> TARGET_ACCELERATION = define(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SELECTED_SLOT = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GLOBAL_BUFFER = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GLOBAL_BUFFER_SIZE = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> STATUS_TEXT = define(EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> INVENTORY_SIZE = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIGHT_COLOR = define(EntityDataSerializers.INT);

    private static final String TAG_DATA = "oc:info";
    private static final String TAG_MACHINE = "oc:machine";
    private static final String TAG_CONTROL = "oc:control";
    private static final String TAG_INVENTORY = "oc:inventory";
    private static final String TAG_TARGET = "oc:target";
    private static final String TAG_TARGET_ACCELERATION = "oc:targetAcceleration";
    private static final String TAG_SELECTED_SLOT = "oc:selectedSlot";
    private static final String TAG_SELECTED_TANK = "oc:selectedTank";
    private static final String TAG_STATUS_TEXT = "oc:statusText";
    private static final String TAG_LIGHT_COLOR = "oc:lightColor";
    private static final String TAG_OWNER = "oc:owner";
    private static final String TAG_OWNER_UUID = "oc:ownerUuid";

    private static <T> EntityDataAccessor<T> define(net.minecraft.network.syncher.EntityDataSerializer<T> type) {
        return SynchedEntityData.defineId(DroneEntity.class, type);
    }

    private DroneData data = new DroneData();

    // Server side
    private final @Nullable Machine machine;
    private final @Nullable DroneComponent control;
    private @Nullable ItemComponents components;
    private @Nullable AgentPlayer player;
    private final BlockBreaking breaking = new BlockBreaking(this);
    private final NonNullList<ItemStack> items = NonNullList.withSize(MAX_INVENTORY, ItemStack.EMPTY);
    private final Container mainInventory = new MainInventory();
    private final Container equipmentInventory = new SimpleContainer(0);
    private int selectedTank;
    private String ownerName;
    private UUID ownerUUID;
    private int lastEnergyUpdate;
    private boolean relativeTarget;
    /**
     * Its state when its chunk stopped being tracked, which happens before entities are saved and unloaded. Its
     * computer is let go of then, so this is what gets saved; restored if it's tracked again instead.
     */
    private @Nullable CompoundTag frozen;

    // Client side
    private @Nullable Vec3 lerpPosition;
    private int lerpSteps;
    public final float[][] targetFlapAngles = new float[4][2];
    public final float[][] flapAngles = new float[4][2];
    private int nextFlapChange;
    public float bodyAngle = (float) (Math.random() * 90);
    private float angularVelocity;
    private int nextAngularVelocityChange;

    public DroneEntity(EntityType<? extends DroneEntity> type, Level level) {
        super(type, level);
        IntegrationConfig integration = ConfigModules.get(IntegrationConfig.class);
        ownerName = integration.fakePlayerName;
        ownerUUID = integration.fakePlayerProfile().getId();
        if (!level.isClientSide()) {
            machine = MachineAPIImpl.INSTANCE.create(this);
            machine.setCostPerTick(ConfigModules.get(PowerConfig.class).droneCost);
            control = new DroneComponent(this);
        } else {
            machine = null;
            control = null;
        }
    }

    public DroneEntity(Level level) {
        this(OCEntities.DRONE.get(), level);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(RUNNING, false);
        entityData.define(TARGET, new Vector3f());
        entityData.define(TARGET_ACCELERATION, 0f);
        entityData.define(SELECTED_SLOT, 0);
        entityData.define(GLOBAL_BUFFER, 0);
        entityData.define(GLOBAL_BUFFER_SIZE, 100);
        entityData.define(STATUS_TEXT, "");
        entityData.define(INVENTORY_SIZE, 0);
        entityData.define(LIGHT_COLOR, DEFAULT_LIGHT_COLOR);
    }

    // ----------------------------------------------------------------------- //
    // Setup

    public void initializeFromStack(ItemStack stack, @Nullable Player placer, Vec3 position) {
        data = new DroneData(stack);
        components = null;
        if (control != null && control.node() instanceof Connector connector) {
            connector.changeBuffer(data.storedEnergy - connector.localBuffer());
        }
        setInventorySize(computeInventorySize());
        if (placer instanceof AgentPlayer agent) {
            ownerName = agent.agent().ownerName();
            ownerUUID = agent.agent().ownerUUID();
        } else if (placer != null) {
            ownerName = placer.getName().getString();
            ownerUUID = placer.getUUID();
        }
        setPos(position);
        setTarget(position);
    }

    private ItemComponents components() {
        if (components == null) {
            components = new ItemComponents(this, Drone.class, () -> machine == null ? null : machine.node(),
                    data.components.size());
            for (int i = 0; i < data.components.size(); i++) {
                components.items().set(i, data.components.get(i));
            }
        }
        return components;
    }

    private int computeInventorySize() {
        int size = 0;
        for (ItemStack stack : data.components) {
            if (!stack.isEmpty() &&
                    DriverRegistry.INSTANCE.installedDriverFor(stack, Drone.class) instanceof Inventory driver) {
                size += Math.max(1, driver.inventoryCapacity(stack) / 4);
            }
        }
        return Math.min(MAX_INVENTORY, size);
    }

    private void ensureNetwork() {
        if (machine != null && machine.node() != null && machine.node().network() == null) {
            NetworkAPIImpl.INSTANCE.joinNewNetwork(machine.node());
        }
    }

    public boolean start() {
        if (machine == null || machine.isRunning()) {
            return false;
        }
        setTarget(new Vec3(Math.floor(getX()) + 0.5, Math.round(getY()) + 0.5, Math.floor(getZ()) + 0.5));
        setTargetAcceleration(MAX_ACCELERATION);
        ensureNetwork();
        return machine.start();
    }

    public boolean stop() {
        if (machine == null || !machine.isRunning()) {
            return false;
        }
        return machine.stop();
    }

    public @Nullable DroneComponent control() {
        return control;
    }

    public DroneData data() {
        return data;
    }

    // ----------------------------------------------------------------------- //

    public boolean isRunning() {
        return entityData.get(RUNNING);
    }

    @Override
    public Vec3 getTarget() {
        Vector3f target = entityData.get(TARGET);
        return new Vec3(target.x(), target.y(), target.z());
    }

    @Override
    public void setTarget(Vec3 value) {
        entityData.set(TARGET, new Vector3f(Math.round(value.x * 4) / 4f, Math.round(value.y * 4) / 4f,
                Math.round(value.z * 4) / 4f));
    }

    @Override
    public Vec3 getVelocity() {
        return getDeltaMovement();
    }

    public float targetAcceleration() {
        return entityData.get(TARGET_ACCELERATION);
    }

    public void setTargetAcceleration(float value) {
        entityData.set(TARGET_ACCELERATION, Math.max(0, Math.min(MAX_ACCELERATION, value)));
    }

    public int globalBuffer() {
        return entityData.get(GLOBAL_BUFFER);
    }

    public int globalBufferSize() {
        return entityData.get(GLOBAL_BUFFER_SIZE);
    }

    public String statusText() {
        return entityData.get(STATUS_TEXT);
    }

    public void setStatusText(@Nullable String value) {
        StringBuilder text = new StringBuilder();
        if (value != null) {
            String[] lines = value.split("\\R", -1);
            for (int i = 0; i < Math.min(2, lines.length); i++) {
                if (i > 0) {
                    text.append('\n');
                }
                text.append(lines[i], 0, Math.min(10, lines[i].length()));
            }
        }
        entityData.set(STATUS_TEXT, text.toString());
    }

    public int lightColor() {
        return entityData.get(LIGHT_COLOR);
    }

    public void setLightColor(int color) {
        entityData.set(LIGHT_COLOR, color & 0xFFFFFF);
    }

    private void setInventorySize(int size) {
        entityData.set(INVENTORY_SIZE, size);
        setSelectedSlot(selectedSlot());
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            serverTick();
            fly();
        } else {
            tickLerp();
            if (isRunning()) {
                clientTick();
            }
        }
    }

    private void serverTick() {
        if (relativeTarget) {
            relativeTarget = false;
            setTarget(position().add(getTarget()));
        }
        if (machine == null) {
            return;
        }
        ensureNetwork();
        if (isInWaterOrBubble() || isInLava()) {
            machine.stop();
        }
        machine.update();
        components().update();
        breaking.tick();
        entityData.set(RUNNING, machine.isRunning());
        if (control != null && control.node() instanceof Connector connector) {
            int buffer = (int) Math.round(connector.globalBuffer());
            if (Math.abs(lastEnergyUpdate - buffer) > 1 || level().getGameTime() % 200 == 0) {
                lastEnergyUpdate = buffer;
                entityData.set(GLOBAL_BUFFER, buffer);
                entityData.set(GLOBAL_BUFFER_SIZE, (int) connector.globalBufferSize());
            }
        }
    }

    private void clientTick() {
        var random = level().random;
        nextFlapChange--;
        nextAngularVelocityChange--;
        if (nextFlapChange < 0) {
            nextFlapChange = 5 + random.nextInt(10);
            for (int i = 0; i < 2; i++) {
                int flap = random.nextInt(targetFlapAngles.length);
                targetFlapAngles[flap][0] = (float) Math.toRadians(random.nextFloat() * 4 - 2);
                targetFlapAngles[flap][1] = (float) Math.toRadians(random.nextFloat() * 4 - 2);
            }
        }
        if (nextAngularVelocityChange < 0) {
            if (angularVelocity != 0) {
                angularVelocity = 0;
                nextAngularVelocityChange = 20;
            } else {
                angularVelocity = random.nextBoolean() ? 0.1f : -0.1f;
                nextAngularVelocityChange = 100;
            }
        }
        for (int i = 0; i < flapAngles.length; i++) {
            flapAngles[i][0] = flapAngles[i][0] * 0.7f + targetFlapAngles[i][0] * 0.3f;
            flapAngles[i][1] = flapAngles[i][1] * 0.7f + targetFlapAngles[i][1] * 0.3f;
        }
        bodyAngle += angularVelocity;
    }

    private void fly() {
        noPhysics = !level().noCollision(this, getBoundingBox().deflate(1.0E-7));

        Vec3 motion = getDeltaMovement();
        if (isRunning()) {
            Vec3 target = getTarget();
            Vec3 toTarget = target.subtract(position());
            double distance = toTarget.length();
            if (distance > 0 && (distance > 0.005f || motion.lengthSqr() > 0.005f)) {
                double acceleration = Math.min(targetAcceleration(), distance) / distance;
                motion = motion.add(toTarget.scale(acceleration));
                motion = new Vec3(clampVelocity(motion.x), clampVelocity(motion.y), clampVelocity(motion.z));
            } else {
                motion = Vec3.ZERO;
                setPos(target);
            }
        } else {
            motion = motion.add(0, -GRAVITY, 0);
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, getDeltaMovement());

        motion = getDeltaMovement();
        if (isRunning()) {
            setDeltaMovement(motion.scale(DRAG));
        } else {
            BlockPos below = getBlockPosBelowThatAffectsMyMovement();
            float groundDrag = level().getBlockState(below).getFriction(level(), below, this) * DRAG;
            double y = motion.y * DRAG;
            if (onGround()) {
                y *= -0.5;
            }
            setDeltaMovement(motion.x * groundDrag, y, motion.z * groundDrag);
        }
    }

    private static double clampVelocity(double value) {
        return Math.max(-MAX_VELOCITY, Math.min(MAX_VELOCITY, value));
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpPosition = new Vec3(x, y, z);
        lerpSteps = Math.max(1, steps);
    }

    private void tickLerp() {
        if (lerpSteps > 0 && lerpPosition != null) {
            Vec3 position = position();
            setPos(position.add(lerpPosition.subtract(position).scale(1.0 / lerpSteps)));
            lerpSteps--;
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (isRunning()) {
            Vec3 direction = new Vec3(attacker.getX() - getX(), attacker.getEyeY() - getY(),
                    attacker.getZ() - getZ()).normalize();
            if (machine != null) {
                if (ConfigModules.get(ComputerConfig.class).inputUsername) {
                    machine.signal("hit", direction.x, direction.z, direction.y, attacker.getName().getString());
                } else {
                    machine.signal("hit", direction.x, direction.z, direction.y);
                }
            }
            setDeltaMovement(getDeltaMovement().subtract(direction).scale(0.5));
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isRemoved()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (Wrenches.isWrench(player.getItemInHand(hand))) {
                if (!level().isClientSide()) {
                    Wrenches.used(player, player.getItemInHand(hand), blockPosition());
                    kill();
                }
            } else if (!level().isClientSide() && machine != null && !machine.isRunning()) {
                start();
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, p) -> new DroneMenu(id, inventory, this), getDisplayName()),
                    buffer -> buffer.writeVarInt(getId()));
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, @Nullable UseOnContext context) {
        return new Node[] { machine == null ? null : machine.node() };
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public void kill() {
        if (isRemoved()) {
            return;
        }
        if (!level().isClientSide()) {
            ItemEntity entity = new ItemEntity(level(), getX(), getY(), getZ(), createItemStack());
            entity.setPickUpDelay(15);
            level().addFreshEntity(entity);
            for (int i = 0; i < items.size(); i++) {
                spawnStack(items.get(i), null);
                items.set(i, ItemStack.EMPTY);
            }
        }
        super.kill();
    }

    public ItemStack createItemStack() {
        if (components != null && machine != null) {
            components.saveAll();
        }
        if (control != null && control.node() instanceof Connector connector) {
            data.storedEnergy = (int) connector.localBuffer();
        }
        return data.createItemStack();
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (machine == null) {
            return;
        }
        RemovalReason reason = getRemovalReason();
        breaking.stop();
        if (reason == null) {
            if (frozen == null) {
                CompoundTag state = new CompoundTag();
                saveState(state);
                frozen = state;
            }
        } else if (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) {
            machine.stop();
        }
        if (machine.node() != null) {
            List<Node> nodes = new ArrayList<>();
            if (machine.node().network() != null) {
                machine.node().network().nodes().forEach(nodes::add);
            }
            nodes.forEach(Node::remove);
        }
    }

    @Override
    public @Nullable Entity changeDimension(ServerLevel destination, ITeleporter teleporter) {
        Vec3 target = getTarget();
        setTarget(target.subtract(position()));
        Entity result = super.changeDimension(destination, teleporter);
        if (result == null) {
            setTarget(target);
        }
        return result;
    }

    @Override
    public void restoreFrom(Entity entity) {
        super.restoreFrom(entity);
        relativeTarget = entity instanceof DroneEntity;
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        data = new DroneData();
        data.load(tag.getCompound(TAG_DATA));
        components = null;
        items.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound(TAG_INVENTORY), items);
        setInventorySize(computeInventorySize());
        if (machine != null) {
            machine.load(tag.getCompound(TAG_MACHINE));
        }
        if (control != null) {
            control.load(tag.getCompound(TAG_CONTROL));
        }
        ListTag target = tag.getList(TAG_TARGET, Tag.TAG_DOUBLE);
        if (target.size() == 3) {
            setTarget(new Vec3(target.getDouble(0), target.getDouble(1), target.getDouble(2)));
        }
        setTargetAcceleration(tag.getFloat(TAG_TARGET_ACCELERATION));
        setSelectedSlot(tag.getInt(TAG_SELECTED_SLOT));
        selectedTank = tag.getInt(TAG_SELECTED_TANK);
        setStatusText(tag.getString(TAG_STATUS_TEXT));
        setLightColor(tag.contains(TAG_LIGHT_COLOR) ? tag.getInt(TAG_LIGHT_COLOR) : DEFAULT_LIGHT_COLOR);
        if (tag.contains(TAG_OWNER)) {
            ownerName = tag.getString(TAG_OWNER);
        }
        if (tag.hasUUID(TAG_OWNER_UUID)) {
            ownerUUID = tag.getUUID(TAG_OWNER_UUID);
        }
        player = null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (frozen != null) {
            tag.merge(frozen.copy());
        } else {
            saveState(tag);
        }
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (frozen != null && machine != null) {
            CompoundTag state = frozen;
            frozen = null;
            readAdditionalSaveData(state);
        }
    }

    private void saveState(CompoundTag tag) {
        if (components != null && machine != null) {
            components.saveAll();
        }
        if (control != null && control.node() instanceof Connector connector) {
            data.storedEnergy = (int) connector.localBuffer();
        }
        CompoundTag info = new CompoundTag();
        data.save(info);
        tag.put(TAG_DATA, info);
        tag.put(TAG_INVENTORY, ContainerHelper.saveAllItems(new CompoundTag(), items));
        if (machine != null) {
            CompoundTag machineTag = new CompoundTag();
            machine.save(machineTag);
            tag.put(TAG_MACHINE, machineTag);
        }
        if (control != null) {
            CompoundTag controlTag = new CompoundTag();
            control.save(controlTag);
            tag.put(TAG_CONTROL, controlTag);
        }
        Vec3 target = getTarget();
        ListTag targetTag = new ListTag();
        targetTag.add(DoubleTag.valueOf(target.x));
        targetTag.add(DoubleTag.valueOf(target.y));
        targetTag.add(DoubleTag.valueOf(target.z));
        tag.put(TAG_TARGET, targetTag);
        tag.putFloat(TAG_TARGET_ACCELERATION, targetAcceleration());
        tag.putInt(TAG_SELECTED_SLOT, selectedSlot());
        tag.putInt(TAG_SELECTED_TANK, selectedTank);
        tag.putString(TAG_STATUS_TEXT, statusText());
        tag.putInt(TAG_LIGHT_COLOR, lightColor());
        tag.putString(TAG_OWNER, ownerName);
        tag.putUUID(TAG_OWNER_UUID, ownerUUID);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public double xPosition() {
        return getX();
    }

    @Override
    public double yPosition() {
        return getY();
    }

    @Override
    public double zPosition() {
        return getZ();
    }

    @Override
    public void markDirty() {}

    @Override
    public @Nullable Machine machine() {
        return machine;
    }

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : data.components) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public int componentSlot(String address) {
        return components == null ? -1 : components.componentSlot(address);
    }

    @Override
    public void onMachineConnect(Node node) {
        if (machine == null || node != machine.node()) {
            return;
        }
        if (node instanceof Connector connector) {
            connector.setLocalBufferSize(0);
        }
        if (control != null && control.node() != null) {
            node.connect(control.node());
        }
        components().connect();
    }

    @Override
    public void onMachineDisconnect(Node node) {
        if (machine != null && node == machine.node()) {
            if (control != null && control.node() != null) {
                control.node().remove();
            }
            if (components != null) {
                components.disconnect();
            }
        }
    }

    @Override
    public int tier() {
        return data.tier;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Direction facing() {
        return Direction.SOUTH;
    }

    @Override
    public Direction toGlobal(Direction value) {
        return value;
    }

    @Override
    public Direction toLocal(Direction value) {
        return value;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Container equipmentInventory() {
        return equipmentInventory;
    }

    @Override
    public Container mainInventory() {
        return mainInventory;
    }

    @Override
    public MultiTank tank() {
        return new MultiTank() {

            @Override
            public int tankCount() {
                return tanks().size();
            }

            @Override
            public IFluidTank getFluidTank(int index) {
                List<IFluidTank> tanks = tanks();
                return index >= 0 && index < tanks.size() ? tanks.get(index) : null;
            }
        };
    }

    private List<IFluidTank> tanks() {
        List<IFluidTank> result = new ArrayList<>();
        if (components != null) {
            for (ManagedEnvironment component : components.components()) {
                if (component instanceof IFluidTank tank) {
                    result.add(tank);
                }
            }
        }
        return result;
    }

    @Override
    public int selectedSlot() {
        return entityData.get(SELECTED_SLOT);
    }

    @Override
    public void setSelectedSlot(int index) {
        entityData.set(SELECTED_SLOT, Math.max(0, Math.min(Math.max(0, inventorySize() - 1), index)));
    }

    @Override
    public int selectedTank() {
        return selectedTank;
    }

    @Override
    public void setSelectedTank(int index) {
        selectedTank = index;
    }

    @Override
    public FakePlayer player() {
        if (player == null) {
            player = new AgentPlayer((ServerLevel) level(), this);
        }
        player.updatePosition(facing(), facing());
        return player;
    }

    @Override
    public String name() {
        return data.name;
    }

    @Override
    public void setName(String name) {
        data.name = name;
    }

    @Override
    public String ownerName() {
        return ownerName;
    }

    @Override
    public UUID ownerUUID() {
        return ownerUUID;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public BlockPos pos() {
        return blockPosition();
    }

    @Override
    public ItemStack tool() {
        return ItemStack.EMPTY;
    }

    @Override
    public void setTool(ItemStack stack) {
        if (!stack.isEmpty()) {
            spawnStack(insert(stack), null);
        }
    }

    @Override
    public int inventorySize() {
        return entityData.get(INVENTORY_SIZE);
    }

    @Override
    public ItemStack inventoryItem(int slot) {
        return slot >= 0 && slot < inventorySize() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setInventoryItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < MAX_INVENTORY) {
            items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        int size = inventorySize();
        if (stack.isEmpty() || size == 0) {
            return stack;
        }
        int selected = selectedSlot();
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < size && !stack.isEmpty(); i++) {
                int slot = (selected + i) % size;
                ItemStack existing = items.get(slot);
                if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                    int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                    if (moved > 0) {
                        existing.grow(moved);
                        stack.shrink(moved);
                    }
                } else if (pass == 1 && existing.isEmpty()) {
                    items.set(slot, stack.copy());
                    stack.setCount(0);
                }
            }
        }
        return stack;
    }

    @Override
    public void spawnStack(ItemStack stack, @Nullable Direction direction) {
        if (stack.isEmpty()) {
            return;
        }
        Vec3 at = direction == null ? position() : Vec3.atCenterOf(pos().relative(direction));
        ItemEntity entity = new ItemEntity(level(), at.x, at.y, at.z, stack.copy());
        if (direction != null) {
            entity.setDeltaMovement(direction.getStepX() * 0.1, direction.getStepY() * 0.1, direction.getStepZ() * 0.1);
        }
        entity.setPickUpDelay(10);
        level().addFreshEntity(entity);
    }

    @Override
    public BlockBreaking breaking() {
        return breaking;
    }

    // ----------------------------------------------------------------------- //

    private final class MainInventory implements Container {

        @Override
        public int getContainerSize() {
            return inventorySize();
        }

        @Override
        public boolean isEmpty() {
            return items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public @NotNull ItemStack getItem(int slot) {
            return inventoryItem(slot);
        }

        @Override
        public @NotNull ItemStack removeItem(int slot, int amount) {
            return slot >= 0 && slot < inventorySize() ? ContainerHelper.removeItem(items, slot, amount) :
                    ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack removeItemNoUpdate(int slot) {
            return slot >= 0 && slot < inventorySize() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, @NotNull ItemStack stack) {
            setInventoryItem(slot, stack);
        }

        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return slot >= 0 && slot < inventorySize();
        }

        @Override
        public void setChanged() {}

        @Override
        public boolean stillValid(@NotNull Player player) {
            return isAlive() && player.distanceToSqr(DroneEntity.this) < 64 &&
                    (machine == null || machine.canInteract(player.getName().getString()));
        }

        @Override
        public void clearContent() {
            items.replaceAll(stack -> ItemStack.EMPTY);
        }
    }
}
