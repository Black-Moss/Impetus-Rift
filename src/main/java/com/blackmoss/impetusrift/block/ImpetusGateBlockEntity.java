package com.blackmoss.impetusrift.block;

import com.blackmoss.impetusrift.ImpetusRift;
import com.blackmoss.impetusrift.energy.network.IImpetusNode;
import com.blackmoss.impetusrift.energy.network.ImpetusConnection;
import com.blackmoss.impetusrift.energy.network.ImpetusNetworkManager;
import com.blackmoss.impetusrift.energy.network.ImpetusNodePorts;
import com.blackmoss.impetusrift.registry.IRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unused")
public class ImpetusGateBlockEntity extends BlockEntity implements IImpetusNode {
    private static final long GATE_TRANSFER = 1000L;
    private static final long RECENT_ENERGY_WINDOW = 20L;
    private static final int GATE_POLL_INTERVAL = 5;

    private long buffer = 0L;
    private long lastEnergyGameTime = -1L;

    private boolean enabled = true;

    private int ticks;
    private List<BlockPos> connectedTargets = new ArrayList<>();

    public ImpetusGateBlockEntity(BlockPos pos, BlockState state) {
        super(IRBlockEntities.IMPETUS_GATE.get(), pos, state);
    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, ImpetusGateBlockEntity gate) {
        gate.tick();
    }

    @Override
    public @NonNull BlockPos getNodePos() {
        return worldPosition;
    }

    @Override
    public @Nullable Level getNodeLevel() {
        return level;
    }

    @Override
    public @NonNull ImpetusNodePorts getPorts() {
        return ImpetusNodePorts.of(1, 1);
    }

    public boolean isBlocking() {
        return !enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        if (enabled == value) {
            return;
        }
        enabled = value;
        setChanged();
        syncToClient();
    }

    public void updateFromRedstone() {
        if (level == null) {
            return;
        }
        setEnabled(!level.hasNeighborSignal(worldPosition));
    }

    @Override
    public boolean canReceive() {
        return !isBlocking() && getEnergyStored() < getMaxEnergyStored();
    }

    @Override
    public boolean canExtract() {
        return !isBlocking() && getEnergyStored() > 0;
    }

    @Override
    public long receiveEnergy(long maxReceive, boolean simulate) {
        if (isBlocking()) {
            return 0L;
        }
        long free = GATE_TRANSFER - buffer;
        if (free <= 0L) {
            return 0L;
        }
        long accepted = Math.min(maxReceive, free);
        if (!simulate) {
            buffer += accepted;
            markRecentEnergy();
            setChanged();
        }
        return accepted;
    }

    @Override
    public long extractEnergy(long maxExtract, boolean simulate) {
        if (isBlocking()) {
            return 0L;
        }
        long extracted = Math.min(maxExtract, buffer);
        if (!simulate && extracted > 0L) {
            buffer -= extracted;
            markRecentEnergy();
            setChanged();
        }
        return extracted;
    }

    @Override
    public long getEnergyStored() {
        return buffer;
    }

    @Override
    public long getMaxEnergyStored() {
        return GATE_TRANSFER;
    }

    @Override
    public boolean hasRecentEnergy() {
        return level != null
                && lastEnergyGameTime >= 0
                && (level.getGameTime() - lastEnergyGameTime) <= RECENT_ENERGY_WINDOW;
    }

    private void markRecentEnergy() {
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        boolean wasIdle = lastEnergyGameTime < 0L || now - lastEnergyGameTime > RECENT_ENERGY_WINDOW;
        lastEnergyGameTime = now;
        if (wasIdle) {
            updateConnectedTargets();
            syncToClient();
        }
    }

    @Override
    public List<BlockPos> getBeamTargetPositions() {
        return connectedTargets;
    }

    @Override
    public Vec3 getBeamEndpoint() {
        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        double x = worldPosition.getX();
        double y = worldPosition.getY();
        double z = worldPosition.getZ();
        return switch (facing) {
            case DOWN -> new Vec3(x + 0.5, y + 0.5625, z + 0.5);
            case UP -> new Vec3(x + 0.5, y + 0.4375, z + 0.5);
            case NORTH -> new Vec3(x + 0.5, y + 0.5, z + 0.5625);
            case SOUTH -> new Vec3(x + 0.5, y + 0.5, z + 0.4375);
            case EAST -> new Vec3(x + 0.4375, y + 0.5, z + 0.5);
            case WEST -> new Vec3(x + 0.5625, y + 0.5, z + 0.5);
        };
    }

    private void updateConnectedTargets() {
        if (level == null || level.isClientSide()) {
            return;
        }
        ImpetusNetworkManager manager = ImpetusNetworkManager.get(level);
        if (manager == null) {
            return;
        }
        List<BlockPos> targets = manager.getConnectionsFrom(worldPosition).stream()
                .map(ImpetusConnection::targetPos)
                .toList();
        if (!connectedTargets.equals(targets)) {
            connectedTargets = new ArrayList<>(targets);
            setChanged();
        }
    }

    private void tick() {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (++ticks % GATE_POLL_INTERVAL == 0) {
            setEnabled(!level.hasNeighborSignal(worldPosition));
            updateConnectedTargets();
            syncToClient();
        }
    }

    protected final void syncToClient() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState current = getBlockState();
        level.sendBlockUpdated(getBlockPos(), current, current, 3);
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Buffer", buffer);
        output.putLong("LastEnergyTime", lastEnergyGameTime);
        output.putBoolean("Enabled", enabled);
        output.putInt("BeamTargets", connectedTargets.size());
        for (int i = 0; i < connectedTargets.size(); i++) {
            BlockPos target = connectedTargets.get(i);
            output.putInt("BT" + i + "X", target.getX());
            output.putInt("BT" + i + "Y", target.getY());
            output.putInt("BT" + i + "Z", target.getZ());
        }
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        buffer = Math.max(0L, input.getLongOr("Buffer", 0L));
        lastEnergyGameTime = input.getLongOr("LastEnergyTime", -1L);
        enabled = input.getBooleanOr("Enabled", true);
        int count = Math.clamp(input.getIntOr("BeamTargets", 0), 0, 64);
        connectedTargets = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int x = input.getIntOr("BT" + i + "X", 0);
            int y = input.getIntOr("BT" + i + "Y", 0);
            int z = input.getIntOr("BT" + i + "Z", 0);
            connectedTargets.add(new BlockPos(x, y, z));
        }
    }

    @Override
    public @NonNull CompoundTag getUpdateTag(HolderLookup.@NonNull Provider registries) {
        CompoundTag nbt = super.getUpdateTag(registries);
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), ImpetusRift.LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            saveAdditional(output);
            nbt.merge(output.buildResult());
        }
        return nbt;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
