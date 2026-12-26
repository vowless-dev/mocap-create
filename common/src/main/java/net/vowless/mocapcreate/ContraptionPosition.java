package net.vowless.mocapcreate;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.mt1006.mocap.api.v1.extension.MocapRecordingData;
import net.mt1006.mocap.api.v1.extension.actions.MocapActionContext;
import net.mt1006.mocap.api.v1.extension.actions.MocapStateAction;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/** Position on the contraption the entity stands on. Without a contraption mocap moves it as usual. */
public class ContraptionPosition implements MocapStateAction
{
	private static final double PRECISION = 0.0001;
	private static final double JUMP_HEIGHT = 1.5;
	private final @Nullable ContraptionId contraption;
	private final Vec3 pos;

	private ContraptionPosition(@Nullable ContraptionId contraption, Vec3 pos)
	{
		this.contraption = contraption;
		this.pos = pos;
	}

	public ContraptionPosition(Reader reader)
	{
		contraption = reader.readBoolean() ? ContraptionId.read(reader) : null;
		pos = contraption != null ? new Vec3(reader.readDouble(), reader.readDouble(), reader.readDouble()) : Vec3.ZERO;
	}

	public static ContraptionPosition fromEntity(Entity entity)
	{
		AbstractContraptionEntity contraption = entity.isPassenger() ? null : getContraptionBelow(entity);
		return contraption != null
				? new ContraptionPosition(ContraptionId.of(contraption), contraption.toLocalVector(entity.position(), 1.0f))
				: new ContraptionPosition(null, Vec3.ZERO);
	}

	/** Create only checks collisions of players on their client, so the server has to look for it. Also works while jumping. */
	private static @Nullable AbstractContraptionEntity getContraptionBelow(Entity entity)
	{
		for (AbstractContraptionEntity contraption : entity.level().getEntitiesOfClass(AbstractContraptionEntity.class, entity.getBoundingBox().inflate(2.0)))
		{
			if (contraption.getContraption() == null || !contraption.isAlive()) { continue; }
			for (double y = 0.05; y <= JUMP_HEIGHT; y += 0.25)
			{
				Vec3 below = entity.position().subtract(0.0, y, 0.0);
				if (isSolid(contraption, below)) { return contraption; }

				BlockPos blockPos = BlockPos.containing(below);
				if (!entity.level().getBlockState(blockPos).getCollisionShape(entity.level(), blockPos).isEmpty()) { break; } // stands on a normal block
			}
		}
		return null;
	}

	private static boolean isSolid(AbstractContraptionEntity contraption, Vec3 pos)
	{
		var info = contraption.getContraption().getBlocks().get(BlockPos.containing(contraption.toLocalVector(pos, 1.0f)));
		BlockState state = info != null ? info.state() : null;
		return state != null && !state.getCollisionShape(contraption.level(), BlockPos.ZERO).isEmpty();
	}

	@Override public boolean differs(MocapStateAction previousAction)
	{
		ContraptionPosition previous = (ContraptionPosition)previousAction;
		return !Objects.equals(contraption, previous.contraption) || pos.distanceToSqr(previous.pos) > PRECISION * PRECISION;
	}

	@Override public boolean shouldBeInitialized()
	{
		return contraption != null;
	}

	@Override public void write(Writer writer, MocapRecordingData recordingData)
	{
		writer.addBoolean(contraption != null);
		if (contraption == null) { return; }
		contraption.write(writer);
		writer.addDouble(pos.x);
		writer.addDouble(pos.y);
		writer.addDouble(pos.z);
	}

	@Override public Result execute(MocapActionContext ctx)
	{
		Entity entity = ctx.getEntity();
		if (entity == null || ContraptionPlayback.isMoved(ctx)) { return Result.IGNORED; }

		ContraptionPlayback.setPosition(entity, contraption != null ? this : null);
		return Result.OK;
	}

	/** Does nothing if the contraption doesn't exist right now, so the entity stays where it was recorded. */
	void apply(Entity entity)
	{
		if (entity.isPassenger()) { return; }
		AbstractContraptionEntity contraptionEntity = contraption.find(entity.level());
		if (contraptionEntity != null) { entity.setPos(contraptionEntity.toGlobalVector(pos, 1.0f)); }
	}
}
