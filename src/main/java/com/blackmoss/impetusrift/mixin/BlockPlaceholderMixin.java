package com.blackmoss.impetusrift.mixin;

import com.blackmoss.impetusrift.block.AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity;
import com.leclowndu93150.thaumaturge.content.infernalfurnace.BlockPlaceholder;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockPlaceholder.class)
public abstract class BlockPlaceholderMixin implements EntityBlock {
    @Override
    public @Nullable BlockEntity newBlockEntity(@NonNull BlockPos pos, BlockState state) {
        if (!state.is(TTBlocks.ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER)) {
            return null;
        }
        return new AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity(pos, state);
    }
}
