package com.blackmoss.impetusrift.block;

import com.blackmoss.impetusrift.api.energy.ImpetusEnergyStorage;
import com.blackmoss.impetusrift.api.network.IImpetusNode;
import com.blackmoss.impetusrift.api.network.ImpetusNetworkManager;
import com.blackmoss.impetusrift.api.network.ImpetusNodePorts;
import com.blackmoss.impetusrift.config.ImpetusRiftServerConfig;
import com.blackmoss.impetusrift.registry.IRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity extends BlockEntity implements IImpetusNode {
    private static final long DEFAULT_CAPACITY = 1000L;
    private static final long MAX_RECEIVE = 500L;

    private final ImpetusEnergyStorage energy = new ImpetusEnergyStorage(capacity(), MAX_RECEIVE, capacity());

    public static long capacity() {
        return ImpetusRiftServerConfig.capacity(
                ImpetusRiftServerConfig.ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER_CAPACITY, DEFAULT_CAPACITY);
    }

    public AdvancedAlchemicalFurnaceAlembicPlaceholderBlockEntity(BlockPos pos, BlockState state) {
        super(IRBlockEntities.ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER.get(), pos, state);
    }

    @Override
    public @NonNull BlockPos getNodePos() {
        return this.getBlockPos();
    }

    @Override
    public @Nullable Level getNodeLevel() {
        return this.level;
    }

    @Override
    public @NonNull ImpetusNodePorts getPorts() {
        return ImpetusNodePorts.of(1, 0);
    }

    @Override
    public int getConnectedInputCount() {
        ImpetusNetworkManager manager = this.level == null ? null : ImpetusNetworkManager.get(this.level);
        return manager == null ? 0 : manager.getConnectionsTo(this.getBlockPos()).size();
    }

    @Override
    public long receiveEnergy(long maxReceive, boolean simulate) {
        long received = this.energy.receiveEnergy(maxReceive, simulate);
        if (received > 0 && !simulate) {
            this.setChanged();
        }
        return received;
    }

    @Override
    public long extractEnergy(long maxExtract, boolean simulate) {
        return 0L;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public long getEnergyStored() {
        return this.energy.getEnergyStored();
    }

    @Override
    public long getMaxEnergyStored() {
        return this.energy.getMaxEnergyStored();
    }

    public void consume(long amount) {
        long taken = this.energy.removeEnergy(amount);
        if (taken > 0) {
            this.setChanged();
        }
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        this.energy.writeToNBT(output);
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        this.energy.readFromNBT(input);
    }
}
