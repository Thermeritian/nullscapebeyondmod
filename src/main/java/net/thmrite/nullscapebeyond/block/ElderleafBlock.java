package net.thmrite.nullscapebeyond.block;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall standing leaf. Placing one puts down 2 blocks (bottom + top); bone meal inserts a middle piece, up to 5 blocks.
 * ROT (0-7) is the orientation of the leaf plane. It is picked at random when placed and copied to every piece, so a whole
 * stalk faces one way; the random position offset comes from the block's offset type (set it to XZ in the properties).
 */
public class ElderleafBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<ElderleafBlock> CODEC = simpleCodec(ElderleafBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final IntegerProperty ROT = IntegerProperty.create("rot", 0, 7);
    public static final int MAX_HEIGHT = 5;
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

    public enum Part implements StringRepresentable {
        BOTTOM("bottom"), MIDDLE("middle"), TOP("top");

        private final String id;

        Part(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public ElderleafBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.BOTTOM).setValue(ROT, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, ROT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    // ------------------------------------------------------------------ placing: 2 blocks

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(ROT, level.getRandom().nextInt(8));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(PART, Part.TOP), 3);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(PART) == Part.BOTTOM) {
            return super.canSurvive(state, level, pos);
        }
        BlockState below = level.getBlockState(pos.below());
        return below.is(this) && below.getValue(PART) != Part.TOP;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (dir == Direction.UP && !neighbor.is(this)) {           // whatever was above is gone
            return switch (state.getValue(PART)) {
                case BOTTOM -> Blocks.AIR.defaultBlockState();       // a stalk is never shorter than 2
                case MIDDLE -> state.setValue(PART, Part.TOP);       // the stalk just got shorter
                case TOP -> state;
            };
        }
        return state;
    }

    // ------------------------------------------------------------------ bone meal: one more middle piece

    private BlockPos topOf(BlockGetter level, BlockPos pos) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(this)) top = top.above();
        return top;
    }

    private BlockPos bottomOf(BlockGetter level, BlockPos pos) {
        BlockPos bottom = pos;
        while (level.getBlockState(bottom.below()).is(this)) bottom = bottom.below();
        return bottom;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos top = topOf(level, pos);
        int height = top.getY() - bottomOf(level, pos).getY() + 1;
        return height < MAX_HEIGHT && level.getBlockState(top.above()).canBeReplaced();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos top = topOf(level, pos);
        BlockState topState = level.getBlockState(top);
        level.setBlock(top, topState.setValue(PART, Part.MIDDLE), 2);
        level.setBlock(top.above(), topState.setValue(PART, Part.TOP), 3);
    }
}
