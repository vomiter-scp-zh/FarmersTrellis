package com.vomiter.farmerstrellis;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TrellisConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue BONEMEAL_GROWTH_IGNORING_CONDITIONS;
    public static final ModConfigSpec.IntValue BONEMEAL_SPREAD_LIMIT;

    static {
        var builder = new ModConfigSpec.Builder();
        BONEMEAL_GROWTH_IGNORING_CONDITIONS = builder
                .comment("Whether bone meal ignores the growth conditions of DEFAULT behaviors.")
                .define("BonemealGrowthIgnoringConditions", true);
        BONEMEAL_SPREAD_LIMIT = builder
                .comment("Maximum number of additional trellis positions reached by one use of bone meal.",
                        "Does not limit the original plant's attempts. Set to 0 to disable follow-ups.")
                .defineInRange("BonemealSpreadLimit", 15, 0, Integer.MAX_VALUE);
        SPEC = builder.build();
    }

    private TrellisConfig() {}
}
