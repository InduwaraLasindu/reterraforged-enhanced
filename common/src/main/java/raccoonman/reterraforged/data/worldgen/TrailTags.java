package raccoonman.reterraforged.data.worldgen;

// Generated from 26.4 by tools/trail-tags.py. Datagen holders have no bound tags.
final class TrailTags {
    static String names(String parent) {
        return switch (parent) {
            case "plains" -> "has_structure/mineshaft has_structure/pillager_outpost has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers has_structure/village_plains is_overworld stronghold_biased_to";
            case "sunflower_plains" -> "has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers is_overworld stronghold_biased_to";
            case "meadow" -> "has_structure/abandoned_camp_meadow has_structure/mineshaft has_structure/pillager_outpost has_structure/ruined_portal_mountain has_structure/stronghold has_structure/trial_chambers has_structure/village_plains is_mountain is_overworld stronghold_biased_to";
            case "cherry_grove" -> "has_structure/abandoned_camp_cherry_grove has_structure/mineshaft has_structure/pillager_outpost has_structure/ruined_portal_mountain has_structure/stronghold has_structure/trial_chambers is_mountain is_overworld stronghold_biased_to";
            case "forest" -> "has_structure/abandoned_camp_forest has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers is_forest is_overworld stronghold_biased_to";
            case "birch_forest" -> "has_structure/abandoned_camp_birch_forest has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers is_forest is_overworld stronghold_biased_to";
            case "old_growth_birch_forest" -> "has_structure/abandoned_camp_old_growth_birch_forest has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trail_ruins has_structure/trial_chambers is_forest is_overworld stronghold_biased_to";
            case "dark_forest" -> "has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers has_structure/woodland_mansion is_forest is_overworld stronghold_biased_to";
            case "flower_forest" -> "has_structure/abandoned_camp_flower_forest has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers is_forest is_overworld stronghold_biased_to";
            case "taiga" -> "has_structure/abandoned_camp_taiga has_structure/mineshaft has_structure/pillager_outpost has_structure/ruined_portal_standard has_structure/stronghold has_structure/trail_ruins has_structure/trial_chambers has_structure/village_taiga is_overworld is_taiga spawns_cold_variant_farm_animals stronghold_biased_to";
            case "old_growth_pine_taiga" -> "has_structure/abandoned_camp_old_growth_pine_taiga has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trail_ruins has_structure/trial_chambers is_overworld is_taiga spawns_cold_variant_farm_animals stronghold_biased_to";
            case "old_growth_spruce_taiga" -> "has_structure/abandoned_camp_old_growth_spruce_taiga has_structure/mineshaft has_structure/ruined_portal_standard has_structure/stronghold has_structure/trail_ruins has_structure/trial_chambers is_overworld is_taiga spawns_cold_variant_farm_animals stronghold_biased_to";
            case "savanna" -> "has_structure/abandoned_camp_savanna has_structure/mineshaft has_structure/pillager_outpost has_structure/ruined_portal_standard has_structure/stronghold has_structure/trial_chambers has_structure/village_savanna is_overworld is_savanna spawns_warm_variant_farm_animals spawns_warm_variant_frogs stronghold_biased_to";
            case "savanna_plateau" -> "has_structure/mineshaft has_structure/ruined_portal_mountain has_structure/stronghold has_structure/trial_chambers is_overworld is_savanna spawns_warm_variant_farm_animals spawns_warm_variant_frogs stronghold_biased_to";
            case "jungle" -> "has_structure/jungle_temple has_structure/mineshaft has_structure/ruined_portal_jungle has_structure/stronghold has_structure/trail_ruins has_structure/trial_chambers is_jungle is_overworld spawns_warm_variant_farm_animals spawns_warm_variant_frogs stronghold_biased_to";
            case "sparse_jungle" -> "has_structure/abandoned_camp_sparse_jungle has_structure/mineshaft has_structure/ruined_portal_jungle has_structure/stronghold has_structure/trial_chambers is_jungle is_overworld spawns_warm_variant_farm_animals spawns_warm_variant_frogs stronghold_biased_to";
            case "windswept_hills" -> "has_structure/mineshaft has_structure/ruined_portal_mountain has_structure/stronghold has_structure/trial_chambers is_hill is_overworld spawns_cold_variant_farm_animals stronghold_biased_to";
            case "windswept_forest" -> "has_structure/abandoned_camp_windswept_forest has_structure/mineshaft has_structure/ruined_portal_mountain has_structure/stronghold has_structure/trial_chambers is_hill is_overworld spawns_cold_variant_farm_animals stronghold_biased_to";
            default -> throw new IllegalArgumentException(parent);
        };
    }
}
