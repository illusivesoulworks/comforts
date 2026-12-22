package com.illusivesoulworks.comforts.test;

import com.illusivesoulworks.comforts.common.ComfortsRegistry;
import com.illusivesoulworks.comforts.common.block.SleepingBagBlock;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Naps in a hammock by day and sleeps in a sleeping bag by night, with real mouse clicks.
 */
public class SleepTest implements FabricClientGameTest {

  private static final int SLEEP_LIMIT = 400;
  private static final int SUNSET = 11999;
  private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
  private static final BlockPos FOOT = new BlockPos(0, -59, 2);
  private static final BlockPos HEAD = FOOT.south();

  @Override
  public void runTest(ClientGameTestContext context) {
    try (TestSingleplayerContext world = context.worldBuilder().create()) {
      TestServerContext server = world.getServer();
      server.runCommand("gamemode survival @a");
      // Test worlds stand still by default, and sleeping only moves a running clock.
      server.runCommand("gamerule advance_time true");
      server.runOnServer(s -> {
        BlockState foot = ComfortsRegistry.HAMMOCKS.get(DyeColor.RED).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        // Neither half may look for the other one before both are there.
        s.overworld().setBlock(FOOT, foot, SILENT);
        s.overworld().setBlock(HEAD, foot.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), SILENT);
      });
      server.runCommand("time set noon");
      server.runCommand("tp @a 0.5 -60 0.5 0 17");
      context.waitTicks(20);
      context.takeScreenshot("hammock");
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(10);
      check(server, ServerPlayer::isSleeping, "The player does not lie in the hammock at noon");
      context.takeScreenshot("hammock-sleeping");
      waitForWaking(context, server);
      long time = server.<Long, RuntimeException>computeOnServer(s -> s.overworld().getDefaultClockTime() % 24000);
      if (time < SUNSET || time >= SUNSET + 200) {
        throw new AssertionError("A nap in the hammock led to " + time + " instead of sunset");
      }

      server.runCommand("setblock 0 -59 3 air");
      server.runCommand("setblock 0 -59 2 air");
      server.runCommand("kill @e[type=item]");
      server.runCommand("item replace entity @a weapon.mainhand with comforts:sleeping_bag_blue");
      server.runCommand("time set midnight");
      server.runCommand("tp @a 0.5 -60 0.5 0 45");
      context.waitTicks(20);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(20);
      check(server, ServerPlayer::isSleeping, "The player does not lie in the sleeping bag at midnight");
      context.takeScreenshot("sleeping-bag");
      waitForWaking(context, server);
      check(server, player -> player.level().isBrightOutside(), "A night in the sleeping bag did not lead to the day");
      check(server, player -> player.getRespawnConfig() == null, "The sleeping bag moved the respawn point");
      check(server, player -> BlockPos.betweenClosedStream(-4, -60, -4, 4, -59, 6)
          .noneMatch(pos -> player.level().getBlockState(pos).getBlock() instanceof SleepingBagBlock), "The sleeping bag was not picked up");
    }
  }

  private static void waitForWaking(ClientGameTestContext context, TestServerContext server) {
    for (int ticks = 0; ticks < SLEEP_LIMIT; ticks += 10) {
      if (!server.<Boolean, RuntimeException>computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().isSleeping())) {
        return;
      }
      context.waitTicks(10);
    }
    throw new AssertionError("The player never woke up");
  }

  private static void check(TestServerContext server, Predicate<ServerPlayer> condition, String failure) {
    if (!server.<Boolean, RuntimeException>computeOnServer(s -> condition.test(s.getPlayerList().getPlayers().getFirst()))) {
      throw new AssertionError(failure);
    }
  }
}
