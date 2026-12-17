package com.vomiter.farmerstrellis;

import net.minecraftforge.common.ForgeConfigSpec;

public final class TrellisConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BONEMEAL_GROWTH_IGNORING_CONDITIONS;
    public static final ForgeConfigSpec.IntValue BONEMEAL_SPREAD_LIMIT;

    static {
        var builder = new ForgeConfigSpec.Builder();
        BONEMEAL_GROWTH_IGNORING_CONDITIONS = builder
                .comment("Whether bone meal ignores the growth conditions of DEFAULT behaviors.")
                .define("BonemealGrowthIgnoringConditions", true);
        BONEMEAL_SPREAD_LIMIT = builder
                .comment("Maximum number of newly planted trellises that can grow from one use of bone meal.",
                        "Does not limit the original plant's attempts. Set to 0 to disable follow-ups.")
                .defineInRange("BonemealSpreadLimit", 15, 0, Integer.MAX_VALUE);
        SPEC = builder.build();
    }

    private TrellisConfig() {}
}
