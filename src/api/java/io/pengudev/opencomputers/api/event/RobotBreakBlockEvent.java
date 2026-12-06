package io.pengudev.opencomputers.api.event;

import io.pengudev.opencomputers.api.internal.Agent;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Cancelable;

public abstract class RobotBreakBlockEvent extends RobotEvent {

  protected RobotBreakBlockEvent(Agent agent) {super(agent);}

  /**
   * Fired when a robot is about to break a block.
   * <br>
   * Canceling this event will prevent the block from getting broken.
   */
  @Cancelable
  public static class Pre extends RobotBreakBlockEvent {
    /**
     * The level in which the block will be broken
     */
    public final Level level;

    /**
     * The block pos at which the block will be broken
     */
    public final BlockPos pos;

    /**
     * The time it takes to break the block
     */
    @Getter
    @Setter
    private double breakTime;

    public Pre(Agent agent, Level level, BlockPos pos, double breakTime) {
      super(agent);
      this.level = level;
      this.pos = pos;
      this.breakTime = breakTime;
    }
  }

  /**
   * Fired after a robot broke a block.
   */
  public static class Post extends RobotBreakBlockEvent {
    /**
     * The amount of experience the block that was broken generated
     */
    public final double experience;

    public Post(Agent agent, double experience) {
      super(agent);
      this.experience = experience;
    }
  }
}
