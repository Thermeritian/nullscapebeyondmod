package net.thmrite.nullscapebeyond.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The spore blossom turned right side up: a flower standing on the ground. Two blocks tall: the lower block is the
 * flower (base, petals and the first part of the stamen), the upper block is the tip of the stamen.
 * Same ambient particles as the spore blossom (spore_blossom_air), spawned around and above it.
 */
public class FlareblossomBlock extends DoublePlantBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public FlareblossomBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER) return;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 14; i++) {
            // vanilla scatters them below the hanging blossom; here they come from above and drift down onto the flower
            spot.set(x + Mth.nextInt(random, -10, 10), y + random.nextInt(10), z + Mth.nextInt(random, -10, 10));
            BlockState there = level.getBlockState(spot);
            if (!there.isCollisionShapeFullBlock(level, spot)) {
                level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, spot.getX() + random.nextDouble(), spot.getY() + random.nextDouble(),
                        spot.getZ() + random.nextDouble(), 0.0, -0.1, 0.0);
            }
        }
    }
}
