package io.pengudev.opencomputers.api.event;

import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

public abstract class SignChangeEvent extends Event {
  public final SignBlockEntity sign;
  public final String[] lines;

  private SignChangeEvent(SignBlockEntity sign, String[] lines) {
    this.sign = sign;
    this.lines = lines;
  }

  @Cancelable
  public static class Pre extends SignChangeEvent {
    public Pre(SignBlockEntity sign, String[] lines) {
      super(sign, lines);
    }
  }

  public static class Post extends SignChangeEvent {
    public Post(SignBlockEntity sign, String[] lines) { super(sign, lines); }
  }
}
