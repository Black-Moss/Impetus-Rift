package com.blackmoss.impetusrift.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ImpetusRiftServerConfig {
    public static final ModConfigSpec.IntValue THRUSTER_SUPER_BOOST_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue THRUSTER_SUPER_BOOST_MIN_SPEED;
    public static final ModConfigSpec.IntValue IMPETUS_DRAINER_EXTRACT_INTERVAL;
    public static final ModConfigSpec.LongValue ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER_CAPACITY;
    public static final ModConfigSpec.LongValue IMPETUS_CELL_CAPACITY;
    public static final ModConfigSpec.LongValue IMPETUS_DIFFUSER_CAPACITY;
    public static final ModConfigSpec.LongValue IMPETUS_DRAINER_CAPACITY;
    public static final ModConfigSpec.LongValue IMPETUS_GENERATOR_CAPACITY;
    public static final ModConfigSpec.LongValue VOID_SIPHON_CAPACITY;
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        THRUSTER_SUPER_BOOST_MULTIPLIER = BUILDER
                .defineInRange("thruster_super_boost_multiplier", 18, 1, Integer.MAX_VALUE);
        THRUSTER_SUPER_BOOST_MIN_SPEED = BUILDER
                .defineInRange("thruster_super_boost_min_speed", 0.8D, 0.0D, 10.0D);
        IMPETUS_DRAINER_EXTRACT_INTERVAL = BUILDER
                .defineInRange("impetus_drainer_extract_interval", 10, 0, 20);

        BUILDER.push("impetus_machine_capacity");

        ADVANCED_ALCHEMICAL_FURNACE_ALEMBIC_PLACEHOLDER_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.advanced_alchemical_furnace_alembic_placeholder_capacity", 1000L, 1L, Integer.MAX_VALUE);
        IMPETUS_CELL_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.impetus_cell_capacity", 500L, 1L, Integer.MAX_VALUE);
        IMPETUS_DIFFUSER_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.impetus_diffuser_capacity", 500L, 1L, Integer.MAX_VALUE);
        IMPETUS_DRAINER_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.impetus_drainer_capacity", 500L, 1L, Integer.MAX_VALUE);
        IMPETUS_GENERATOR_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.impetus_generator_capacity", 100L, 1L, Integer.MAX_VALUE);
        VOID_SIPHON_CAPACITY = BUILDER
                .defineInRange("impetus_machine_capacity.void_siphon_capacity", 100L, 1L, Integer.MAX_VALUE);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public static long capacity(ModConfigSpec.LongValue value, long fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }
}
