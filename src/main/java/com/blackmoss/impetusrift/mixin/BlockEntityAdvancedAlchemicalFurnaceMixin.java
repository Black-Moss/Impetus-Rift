package com.blackmoss.impetusrift.mixin;

import com.blackmoss.impetusrift.block.AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.essentia.advancedfurnace.BlockEntityAdvancedAlchemicalFurnace;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(BlockEntityAdvancedAlchemicalFurnace.class)
public abstract class BlockEntityAdvancedAlchemicalFurnaceMixin extends BlockEntity {
    @Unique
    private static final int IMPETUS_ALEMBIC_COUNT = 4;
    @Unique
    private static final long IMPETUS_ENERGY_PER_ASPECT = 20L;
    @Unique
    private static final int IMPETUS_MIN_COOLDOWN = 5;
    @Unique
    private static final int IMPETUS_COOLDOWN_RANGE = 100;

    @Shadow
    private AspectList aspects;

    @Shadow
    private ItemStack input;

    @Shadow
    private AspectList inputAspects;

    @Shadow
    private int heat;

    @Shadow
    private int perditio;

    @Shadow
    private int aqua;

    @Shadow
    private int cooldown;

    @Shadow
    private int cycleDuration;

    @Shadow
    private boolean assembled;

    protected BlockEntityAdvancedAlchemicalFurnaceMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    private AspectList inputContent() {
        throw new AssertionError();
    }

    @Shadow
    private void changed() {
        throw new AssertionError();
    }

    @Inject(method = "tryProcessInput", at = @At("HEAD"), cancellable = true)
    private void impetusrift$processWithAlembics(CallbackInfo ci) {
        if (this.cooldown > 0 || this.input.isEmpty() || this.level == null) {
            return;
        }
        int points = this.inputContent().totalAmount();
        if (points <= 0 || this.aspects.totalAmount() + points > BlockEntityAdvancedAlchemicalFurnace.MAX_ESSENTIA) {
            return;
        }
        List<AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity> nodes = this.impetusrift$linkedAlembics();
        if (nodes.isEmpty()) {
            return;
        }
        long perNode = (points * IMPETUS_ENERGY_PER_ASPECT + IMPETUS_ALEMBIC_COUNT - 1) / IMPETUS_ALEMBIC_COUNT;
        perNode = Math.min(perNode, AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity.capacity());
        int contributors = 0;
        for (AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity node : nodes) {
            if (node.getEnergyStored() >= perNode) {
                contributors++;
            }
        }
        if (nodes.size() >= IMPETUS_ALEMBIC_COUNT && contributors < IMPETUS_ALEMBIC_COUNT) {
            ci.cancel();
            return;
        }
        if (contributors == 0) {
            return;
        }
        double scale = (double) contributors / IMPETUS_ALEMBIC_COUNT;
        int heatCost = (int) Math.ceil(points * BlockEntityAdvancedAlchemicalFurnace.HEAT_PER_ASPECT * (1.0D - scale));
        int materialCost = (int) Math.ceil(points * (1.0D - scale));
        if (this.heat < heatCost || this.perditio < materialCost || this.aqua < materialCost) {
            return;
        }
        for (AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity node : nodes) {
            if (node.getEnergyStored() >= perNode) {
                node.consume(perNode);
            }
        }
        this.heat -= heatCost;
        this.perditio -= materialCost;
        this.aqua -= materialCost;
        this.aspects = this.aspects.add(this.inputContent());
        this.input = ItemStack.EMPTY;
        this.inputAspects = null;
        float missingHeat = (1.0F - (float) this.heat / BlockEntityAdvancedAlchemicalFurnace.MAX_POWER) * (1.0F - (float) scale);
        int baseCooldown = IMPETUS_MIN_COOLDOWN + Math.round(missingHeat * IMPETUS_COOLDOWN_RANGE);
        this.cooldown = Math.max(1, (int) Math.round(baseCooldown / (1.0D + scale)));
        this.cycleDuration = this.cooldown;
        this.changed();
        ci.cancel();
    }

    @Inject(method = "syncAssembly", at = @At("TAIL"))
    private void impetusrift$ensureNodesOnSync(ServerLevel server, BlockPos pos, CallbackInfo ci) {
        this.impetusrift$ensureAlembicNodes();
    }

    @Inject(method = "rechargeReserves", at = @At("HEAD"), cancellable = true)
    private void impetusrift$skipVisRechargeWhenImpetusOnly(ServerLevel server, BlockPos pos, CallbackInfo ci) {
        if (this.impetusrift$linkedAlembics().size() >= IMPETUS_ALEMBIC_COUNT) {
            ci.cancel();
        }
    }

    @Unique
    private void impetusrift$ensureAlembicNodes() {
        if (!this.assembled || !(this.level instanceof ServerLevel server)) {
            return;
        }
        BlockPos origin = this.getBlockPos();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos corner = origin.offset(direction.getStepX(), 1, direction.getStepZ());
            BlockState state = server.getBlockState(corner);
            if (!state.is(TTBlocks.ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER)) {
                continue;
            }
            if (server.getBlockEntity(corner) != null) {
                continue;
            }
            server.getChunkAt(corner).addAndRegisterBlockEntity(new AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity(corner, state));
        }
    }

    @Unique
    private List<AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity> impetusrift$linkedAlembics() {
        List<AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity> nodes = new ArrayList<>(IMPETUS_ALEMBIC_COUNT);
        if (this.level == null) {
            return nodes;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos corner = this.getBlockPos().offset(direction.getStepX(), 1, direction.getStepZ());
            if (this.level.getBlockEntity(corner) instanceof AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity node && node.getConnectedInputCount() > 0) {
                nodes.add(node);
            }
        }
        return nodes;
    }
}
