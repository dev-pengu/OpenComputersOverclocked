package io.pengudev.opencomputers.api.event;

import io.pengudev.opencomputers.api.network.Node;
import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Events for handling file system access and representing it on the client. <br>
 * This is used to play file system access sounds and render disk activity indicators on some
 * containers (e.g. disk drive, computer, server). <br>
 * Use this to implement rendering of disk access indicators on you own containers / computers /
 * drive bays. <br>
 * Canceling this event is provided to allow registering higher priority event handlers that
 * override default behavior.
 */
@Getter
@Cancelable
public class FileSystemAccessEvent extends Event {
  protected ResourceLocation sound;
  protected Level level;
  protected double x;
  protected double y;
  protected double z;
  protected BlockEntity blockEntity;
  protected CompoundTag data;

  /**
   * Constructor for block entity hosted file systems
   *
   * @param sound the path of the sound effect to play
   * @param blockEntity the block entity hosting the file system
   * @param data the additional data
   */
  protected FileSystemAccessEvent(
      ResourceLocation sound, BlockEntity blockEntity, CompoundTag data) {
    this.sound = sound;
    this.level = blockEntity.getLevel();
    this.x = blockEntity.getBlockPos().getX() + 0.5;
    this.y = blockEntity.getBlockPos().getY() + 0.5;
    this.z = blockEntity.getBlockPos().getZ() + 0.5;
    this.blockEntity = blockEntity;
    this.data = data;
  }

  /**
   * Constructor for arbitrary hosting file systems
   *
   * @param sound the path of the sound effect to play
   * @param level the level the file system lives in
   * @param x the x coordinate of the file system's container
   * @param y the y coordinate of the file system's container
   * @param z the z coordinate of the file system's container
   * @param data the additional data
   */
  protected FileSystemAccessEvent(
      ResourceLocation sound, Level level, double x, double y, double z, CompoundTag data) {
    this.sound = sound;
    this.level = level;
    this.x = x;
    this.y = y;
    this.z = z;
    this.blockEntity = null;
    this.data = data;
  }

  @Getter
  public static final class Server extends FileSystemAccessEvent {
    private Node node;

    public Server(ResourceLocation sound, BlockEntity blockEntity, Node node) {
      super(sound, blockEntity, new CompoundTag());
      this.node = node;
    }

    public Server(ResourceLocation sound, Level level, double x, double y, double z, Node node) {
      super(sound, level, x, y, z, new CompoundTag());
      this.node = node;
    }
  }

  public static final class Client extends FileSystemAccessEvent {
    public Client(ResourceLocation sound, BlockEntity blockEntity, CompoundTag data) {
      super(sound, blockEntity, data);
    }

    public Client(
        ResourceLocation sound, Level level, double x, double y, double z, CompoundTag data) {
      super(sound, level, x, y, z, data);
    }
  }
}
