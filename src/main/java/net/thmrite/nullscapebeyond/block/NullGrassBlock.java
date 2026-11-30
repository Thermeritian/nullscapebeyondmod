package net.thmrite.nullscapebeyond.block;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import net.thmrite.nullscapebeyond.registry.ModBlocks;


public class NullGrassBlock extends GrassBlock {
    public record Plant(Supplier<? extends Block> block, int weight) {
    }

    @Nullable
    private final Supplier<List<Plant>> vegetation;

    public NullGrassBlock(Properties properties) {
        this(properties, null);
    }

    public NullGrassBlock(Properties properties, @Nullable Supplier<List<Plant>> vegetation) {
        super(properties);
        this.vegetation = vegetation;
    }

    private static boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (aboveState.is(Blocks.SNOW) && aboveState.getValue(SnowLayerBlock.LAYERS) == 1) return true;
        if (aboveState.getFluidState().getAmount() == 8) return false;
        int opacity = LightEngine.getLightBlockInto(level, state, pos, aboveState, above, Direction.UP, aboveState.getLightBlock(level, above));
        return opacity < level.getMaxLightLevel();
    }

    private static boolean canPropagate(BlockState state, LevelReader level, BlockPos pos) {
        return canBeGrass(state, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos)) {
            if (!level.isAreaLoaded(pos, 1)) return;
            level.setBlockAndUpdate(pos, ModBlocks.NULLSOIL.get().defaultBlockState());
        } else if (level.getMaxLocalRawBrightness(pos.above()) >= 9) {
            BlockState me = this.defaultBlockState();
            for (int i = 0; i < 4; i++) {
                BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                if (level.getBlockState(target).is(ModBlocks.NULLSOIL.get()) && canPropagate(me, level, target)) {
                    level.setBlockAndUpdate(target, me.setValue(SNOWY, level.getBlockState(target.above()).is(Blocks.SNOW)));
                }
            }
        }
    }


    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return vegetation != null && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (vegetation == null) return;
        List<Plant> plants = vegetation.get();
        int totalWeight = plants.stream().mapToInt(Plant::weight).sum();
        if (totalWeight <= 0) return;

        BlockPos above = pos.above();
        for (int i = 0; i < 128; i++) {
            BlockPos p = above;
            boolean blocked = false;
            for (int j = 0; j < i / 16; j++) {
                p = p.offset(random.nextInt(3) - 1, (random.nextInt(3) - 1) * random.nextInt(3) / 2, random.nextInt(3) - 1);
                if (!level.getBlockState(p.below()).is(this) || level.getBlockState(p).isCollisionShapeFullBlock(level, p)) {
                    blocked = true;
                    break;
                }
            }
            if (blocked) continue;

            BlockState current = level.getBlockState(p);
            if (current.getBlock() instanceof BonemealToTallBlock grass && random.nextInt(10) == 0
                    && grass.isValidBonemealTarget(level, p, current)) {
                grass.performBonemeal(level, random, p, current);
            }
            if (current.isAir()) {
                BlockState plant = pick(plants, totalWeight, random).block().get().defaultBlockState();
                if (!plant.canSurvive(level, p)) continue;
                if (plant.getBlock() instanceof DoublePlantBlock) {
                    if (level.getBlockState(p.above()).isAir()) {
                        DoublePlantBlock.placeAt(level, plant, p, 2);
                    }
                } else {
                    level.setBlock(p, plant, 3);
                }
            }
        }
    }

    private static Plant pick(List<Plant> plants, int totalWeight, RandomSource random) {
        int roll = random.nextInt(totalWeight);
        for (Plant plant : plants) {
            roll -= plant.weight();
            if (roll < 0) return plant;
        }
        return plants.get(plants.size() - 1);
    }
}
