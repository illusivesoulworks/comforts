package com.illusivesoulworks.comforts.data;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nonnull;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;

public record RopesTagCondition() implements ICondition {

  public static final RopesTagCondition INSTANCE = new RopesTagCondition();

  public static MapCodec<RopesTagCondition> CODEC = MapCodec.unit(INSTANCE).stable();

  @Override
  public boolean test(@Nonnull IContext context) {
    return !context.getTag(Tags.Items.ROPES).isEmpty();
  }

  @Nonnull
  @Override
  public MapCodec<? extends ICondition> codec() {
    return CODEC;
  }
}
