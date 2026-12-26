package net.vowless.mocapcreate.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.vowless.mocapcreate.test.harness.ClientGameTestContext;
import net.vowless.mocapcreate.test.harness.FabricClientGameTest;
import net.vowless.mocapcreate.test.harness.TestSingleplayerContext;

import java.util.ArrayList;
import java.util.List;

/** The player rides a train, standing in one recording and sitting in the other one. */
public class TrainTest implements FabricClientGameTest
{
	private static final double SPEED = 0.25;
	private BlockPos start;
	private double trainStart;

	@Override public void runTest(ClientGameTestContext ctx)
	{
		ctx.runOnClient((minecraft) -> minecraft.options.pauseOnLostFocus = false);
		try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings((state) -> state.setAllowCommands(true)).create())
		{
			ctx.waitTicks(60);
			command(ctx, world, "mocap settings recording start_instantly true");
			build(ctx, world);
			trainStart = world.getServer().computeOnServer((server) -> train(level(server)).getX());

			ride(ctx, world, false);
			ride(ctx, world, true);
		}
		System.out.println("TR: test passed");
	}

	private void build(ClientGameTestContext ctx, TestSingleplayerContext world)
	{
		world.getServer().runOnServer((server) ->
		{
			start = player(server).blockPosition().offset(-10, 0, 6);
			for (int x = 0; x < 70; x++) { level(server).setBlockAndUpdate(start.offset(x, 0, 0), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO)); }
		});
		ctx.waitTicks(20);
		BlockPos station = start.offset(4, 0, 4);
		for (int direction = 0; direction < 2; direction++) // one of them is towards the long side
		{
			command(ctx, world, String.format("setblock %d %d %d create:track_station{TargetTrack:{X:0,Y:0,Z:-4},TargetDirection:%db}", station.getX(), station.getY(), station.getZ(), direction));
			ctx.waitTicks(20);
			boolean right = world.getServer().computeOnServer((server) ->
			{
				StationBlockEntity be = (StationBlockEntity)level(server).getBlockEntity(station);
				be.enterAssemblyMode(null);
				System.out.println("TR: station " + be.getStation() + ", direction " + be.getAssemblyDirection());
				return be.getAssemblyDirection() == Direction.EAST;
			});
			if (right) { break; }
			command(ctx, world, String.format("setblock %d %d %d air", station.getX(), station.getY(), station.getZ()));
			ctx.waitTicks(10);
		}

		BlockPos bogey = start.offset(5, 1, 0);
		world.getServer().runOnServer((server) ->
		{
			ServerLevel level = level(server);
			level.setBlockAndUpdate(bogey, AllBlocks.LARGE_BOGEY.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
			BlockPos.betweenClosed(bogey.offset(-2, 1, -1), bogey.offset(2, 1, 1)).forEach((pos) -> level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState()));
			level.setBlockAndUpdate(bogey.offset(2, 2, 0), AllBlocks.TRAIN_CONTROLS.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
			level.setBlockAndUpdate(bogey.offset(0, 2, 0), AllBlocks.SEATS.get(DyeColor.RED).getDefaultState());
			level.addFreshEntity(new SuperGlueEntity(level, new AABB(bogey.offset(-2, 0, -1), bogey.offset(3, 3, 2))));
		});
		ctx.waitTicks(20);
		world.getServer().runOnServer((server) -> ((StationBlockEntity)level(server).getBlockEntity(station)).assemble(player(server).getUUID()));
		ctx.waitTicks(20);
		System.out.println("TR: trains " + world.getServer().computeOnServer((server) -> Create.RAILWAYS.trains.size()) + ", " + world.getServer().computeOnServer((server) ->
		{
			var nbt = level(server).getBlockEntity(station).saveWithoutMetadata();
			return "exception " + nbt.get("LastException");
		}));
		check(world.getServer().computeOnServer((server) -> train(level(server)) != null), "train should be assembled");
	}

	private void ride(ClientGameTestContext ctx, TestSingleplayerContext world, boolean sitting)
	{
		String name = sitting ? "sitting" : "standing";
		moveBack(ctx, world);
		world.getServer().runOnServer((server) ->
		{
			Vec3 pos = train(level(server)).toGlobalVector(new Vec3(-0.5, 2.0, 1.0), 1.0f);
			player(server).teleportTo(pos.x, pos.y, pos.z);
			if (sitting) { train(level(server)).addSittingPassenger(player(server), 0); }
		});
		ctx.waitTicks(20);
		List<Vec3> path = new ArrayList<>(); // the player slides a bit when the train starts
		command(ctx, world, "mocap recording start");
		for (int i = 0; i < 5; i++) { ctx.waitTick(); path.add(world.getServer().computeOnServer((server) -> local(server, player(server)))); }
		double before = world.getServer().computeOnServer((server) -> player(server).getX());
		for (int i = 0; i < 100; i++)
		{
			drive(world, SPEED);
			ctx.waitTick();
			path.add(world.getServer().computeOnServer((server) -> local(server, player(server))));
		}
		drive(world, 0.0);
		double moved = world.getServer().computeOnServer((server) -> player(server).getX()) - before;
		boolean sits = world.getServer().computeOnServer((server) -> player(server).getVehicle() instanceof CarriageContraptionEntity);
		command(ctx, world, "mocap recording stop");
		command(ctx, world, "mocap recording save " + name);
		System.out.println("TR: " + name + ", player moved by " + moved + " at " + path.get(0) + " to " + path.get(path.size() - 1) + ", sits " + sits);
		check(moved > 10.0, "player should be moved by the train");
		check(sits == sitting, "player should be " + name);

		if (sitting) { world.getServer().runOnServer((server) -> player(server).stopRiding()); }
		moveBack(ctx, world);
		world.getServer().runOnServer((server) -> player(server).teleportTo(start.getX() + 12.0, start.getY(), start.getZ() + 8.0));
		ctx.waitTicks(5);
		command(ctx, world, "mocap playback start " + name);
		ctx.waitTicks(5);
		double max = 0.0, client = 0.0;
		int samples = 0, sat = 0;
		for (int i = 0; i < 80; i++)
		{
			drive(world, SPEED * 0.8); // slower than in the recording
			ctx.waitTick();
			Vec3 pos = world.getServer().computeOnServer((server) -> actor(server) != null ? local(server, actor(server)) : null);
			if (pos == null) { break; }
			samples++;
			if (world.getServer().computeOnServer((server) -> actor(server) != null && actor(server).getVehicle() instanceof CarriageContraptionEntity)) { sat++; }
			if (samples < 5) { continue; }
			max = Math.max(max, distance(path, pos));
			client = Math.max(client, ctx.computeOnClient((minecraft) ->
			{
				CarriageContraptionEntity train = train(minecraft.level);
				return train == null ? 0.0 : minecraft.level.players().stream().filter((p) -> p != minecraft.player).findFirst()
						.map((p) -> distance(path, train.toLocalVector(p.position(), 1.0f))).orElse(0.0);
			}));
		}
		drive(world, 0.0);
		System.out.println("TR: " + name + ", actor on the train for " + samples + " ticks, away from its place " + max + ", for players " + client + ", sat for " + sat);
		check(samples > 30, "actor should ride the train");
		check(max < 0.3, "actor should stay at its place, was " + max + " away");
		check(client < 0.6, "players should see it there too, was " + client + " away");
		check(!sitting || sat > samples - 5, "actor should sit");
		command(ctx, world, "mocap playback stop_all");
	}

	/** Distance to the way of the player, also between two recorded positions. */
	private static double distance(List<Vec3> path, Vec3 pos)
	{
		double min = 100.0;
		for (int i = 1; i < path.size(); i++)
		{
			Vec3 from = path.get(i - 1), line = path.get(i).subtract(from);
			double part = line.lengthSqr() > 0.0 ? Math.min(Math.max(pos.subtract(from).dot(line) / line.lengthSqr(), 0.0), 1.0) : 0.0;
			min = Math.min(min, from.add(line.scale(part)).distanceTo(pos));
		}
		return min;
	}

	private static void drive(TestSingleplayerContext world, double speed)
	{
		world.getServer().runOnServer((server) ->
		{
			Train train = Create.RAILWAYS.trains.values().iterator().next();
			if (train.getCurrentStation() != null) { train.leaveStation(); }
			train.manualTick = true;
			train.speed = train.targetSpeed = -speed; // this train is assembled facing west
		});
	}

	private void moveBack(ClientGameTestContext ctx, TestSingleplayerContext world)
	{
		for (int i = 0; i < 300 && world.getServer().computeOnServer((server) -> train(level(server)).getX()) > trainStart + 0.5; i++) { drive(world, -0.4); ctx.waitTick(); }
		drive(world, 0.0);
		ctx.waitTicks(5);
	}

	private static CarriageContraptionEntity train(Level level)
	{
		var player = level.players().get(0);
		return level.getEntitiesOfClass(CarriageContraptionEntity.class, player.getBoundingBox().inflate(100.0)).stream().findFirst().orElse(null);
	}

	private static Vec3 local(MinecraftServer server, ServerPlayer player)
	{
		return train(level(server)).toLocalVector(player.position(), 1.0f);
	}

	private static ServerLevel level(MinecraftServer server)
	{
		return player(server).serverLevel();
	}

	private static ServerPlayer player(MinecraftServer server)
	{
		return server.getPlayerList().getPlayers().get(0);
	}

	private static ServerPlayer actor(MinecraftServer server)
	{
		return level(server).players().stream().filter((p) -> p != player(server)).findFirst().orElse(null);
	}

	private static void command(ClientGameTestContext ctx, TestSingleplayerContext world, String command)
	{
		world.getServer().runOnServer((server) -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute as @a[limit=1] at @s run " + command));
		ctx.waitTick();
	}

	private static void check(boolean condition, String message)
	{
		if (!condition) { throw new AssertionError("TR FAILED: " + message); }
	}
}
