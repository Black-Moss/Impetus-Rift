package com.blackmoss.impetusrift.data.tag;

import com.blackmoss.impetusrift.ImpetusRift;
import com.blackmoss.impetusrift.registry.IRBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public final class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ImpetusRift.MODID);
    }

    @Override
    protected void addTags(HolderLookup.@NonNull Provider registries) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(IRBlocks.IMPETUS_DRAINER.get())
                .add(IRBlocks.IMPETUS_DIFFUSER.get())
                .add(IRBlocks.IMPETUS_GENERATOR.get())
                .add(IRBlocks.IMPETUS_MATRIX.get())
                .add(IRBlocks.IMPETUS_ALTAR_BASE.get())
                .add(IRBlocks.FLUX_INDUCER.get())
                .add(IRBlocks.METASPATIAL_ACCUMULATOR.get())
                .add(IRBlocks.METASPATIAL_EXTRUDER.get())
                .add(IRBlocks.EXTRADIMENSIONAL_MONITOR.get())
                .add(IRBlocks.IMPETUS_RELAY.get())
                .add(IRBlocks.IMPETUS_MIRROR.get())
                .add(IRBlocks.IMPETUS_GATE.get())
                .add(IRBlocks.RIFT_JAR.get());
    }
}