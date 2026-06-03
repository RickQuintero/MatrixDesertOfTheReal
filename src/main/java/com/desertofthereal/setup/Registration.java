package com.desertofthereal.setup;

import com.desertofthereal.DesertOfTheReal;
import com.desertofthereal.block.*;
import com.desertofthereal.worldgen.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class Registration {

    // ---- Blocks ----
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(DesertOfTheReal.MODID);

    public static final DeferredBlock<AshBlock> ASH_BLOCK =
            BLOCKS.registerBlock("ash_block", AshBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .strength(0.5f)
                            .sound(SoundType.SAND));

    public static final DeferredBlock<ScorchedEarthBlock> SCORCHED_EARTH_BLOCK =
            BLOCKS.registerBlock("scorched_earth_block", ScorchedEarthBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DIRT)
                            .requiresCorrectToolForDrops()
                            .strength(0.6f)
                            .sound(SoundType.GRAVEL));

    public static final DeferredBlock<RuinedConcreteBlock> RUINED_CONCRETE_BLOCK =
            BLOCKS.registerBlock("ruined_concrete_block", RuinedConcreteBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops()
                            .strength(1.8f, 6.0f)
                            .sound(SoundType.STONE));

    public static final DeferredBlock<RuinedMetalBlock> RUINED_METAL_BLOCK =
            BLOCKS.registerBlock("ruined_metal_block", RuinedMetalBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.METAL));

    public static final DeferredBlock<DimLightBlock> DIM_LIGHT_BLOCK =
            BLOCKS.registerBlock("dim_light_block", DimLightBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .requiresCorrectToolForDrops()
                            .strength(1.5f, 6.0f)
                            .sound(SoundType.STONE)
                            .lightLevel(state -> 7));

    // Red Machine Lantern — soft red atmospheric light (level 7, same as redstone)
    public static final DeferredBlock<RedMachineLanternBlock> RED_MACHINE_LANTERN =
            BLOCKS.registerBlock("red_machine_lantern", RedMachineLanternBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.FIRE)
                            .requiresCorrectToolForDrops()
                            .strength(2.0f, 6.0f)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 7));

    // ── NEW BLOCKS ─────────────────────────────────────────────────────────

    public static final DeferredBlock<PodCasingBlock> POD_CASING =
            BLOCKS.registerBlock("pod_casing", PodCasingBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .requiresCorrectToolForDrops().strength(1.5f, 4.0f).sound(SoundType.STONE));

    public static final DeferredBlock<PodWindowBlock> POD_WINDOW =
            BLOCKS.registerBlock("pod_window", PodWindowBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops().strength(0.8f, 3.0f).sound(SoundType.STONE));

    public static final DeferredBlock<NutrientFluidBlock> NUTRIENT_FLUID =
            BLOCKS.registerBlock("nutrient_fluid", NutrientFluidBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                            .strength(0.1f).sound(SoundType.HONEY_BLOCK).noCollission());

    public static final DeferredBlock<RawElectromagneticOreBlock> RAW_ELECTROMAGNETIC_ORE =
            BLOCKS.registerBlock("raw_electromagnetic_ore", RawElectromagneticOreBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops().strength(3.0f, 3.0f).sound(SoundType.STONE));

    public static final DeferredBlock<ConductiveCrystalOreBlock> CONDUCTIVE_CRYSTAL_ORE =
            BLOCKS.registerBlock("conductive_crystal_ore", ConductiveCrystalOreBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops().strength(3.0f, 3.0f).sound(SoundType.STONE));

    public static final DeferredBlock<ScorchedIronOreBlock> SCORCHED_IRON_ORE =
            BLOCKS.registerBlock("scorched_iron_ore", ScorchedIronOreBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops().strength(3.0f, 3.0f).sound(SoundType.STONE));

    public static final DeferredBlock<MachineCableBlock> MACHINE_CABLE =
            BLOCKS.registerBlock("machine_cable", MachineCableBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(2.0f, 6.0f)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 7));

    // Machine Circuit Boards — three pattern variants, emissive circuitry, soft light (level 7)
    public static final DeferredBlock<MachineCCircuitBoardBlock> MACHINE_CIRCUIT_BOARD_0 =
            BLOCKS.registerBlock("machine_circuit_board_0", MachineCCircuitBoardBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(1.5f, 4.0f)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 7));

    public static final DeferredBlock<MachineCCircuitBoardBlock> MACHINE_CIRCUIT_BOARD_1 =
            BLOCKS.registerBlock("machine_circuit_board_1", MachineCCircuitBoardBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(1.5f, 4.0f)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 7));

    public static final DeferredBlock<MachineCCircuitBoardBlock> MACHINE_CIRCUIT_BOARD_2 =
            BLOCKS.registerBlock("machine_circuit_board_2", MachineCCircuitBoardBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .requiresCorrectToolForDrops()
                            .strength(1.5f, 4.0f)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 7));

    // ---- Items (BlockItems) ----
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(DesertOfTheReal.MODID);

    public static final DeferredItem<BlockItem> ASH_BLOCK_ITEM =
            ITEMS.registerSimpleBlockItem(ASH_BLOCK);
    public static final DeferredItem<BlockItem> SCORCHED_EARTH_ITEM =
            ITEMS.registerSimpleBlockItem(SCORCHED_EARTH_BLOCK);
    public static final DeferredItem<BlockItem> RUINED_CONCRETE_ITEM =
            ITEMS.registerSimpleBlockItem(RUINED_CONCRETE_BLOCK);
    public static final DeferredItem<BlockItem> RUINED_METAL_ITEM =
            ITEMS.registerSimpleBlockItem(RUINED_METAL_BLOCK);
    public static final DeferredItem<BlockItem> DIM_LIGHT_ITEM =
            ITEMS.registerSimpleBlockItem(DIM_LIGHT_BLOCK);
    public static final DeferredItem<BlockItem> RED_MACHINE_LANTERN_ITEM =
            ITEMS.registerSimpleBlockItem(RED_MACHINE_LANTERN);
    public static final DeferredItem<BlockItem> POD_CASING_ITEM =
            ITEMS.registerSimpleBlockItem(POD_CASING);
    public static final DeferredItem<BlockItem> POD_WINDOW_ITEM =
            ITEMS.registerSimpleBlockItem(POD_WINDOW);
    public static final DeferredItem<BlockItem> NUTRIENT_FLUID_ITEM =
            ITEMS.registerSimpleBlockItem(NUTRIENT_FLUID);
    public static final DeferredItem<BlockItem> RAW_ELECTROMAGNETIC_ORE_ITEM =
            ITEMS.registerSimpleBlockItem(RAW_ELECTROMAGNETIC_ORE);
    public static final DeferredItem<BlockItem> CONDUCTIVE_CRYSTAL_ORE_ITEM =
            ITEMS.registerSimpleBlockItem(CONDUCTIVE_CRYSTAL_ORE);
    public static final DeferredItem<BlockItem> SCORCHED_IRON_ORE_ITEM =
            ITEMS.registerSimpleBlockItem(SCORCHED_IRON_ORE);
    public static final DeferredItem<BlockItem> MACHINE_CABLE_ITEM =
            ITEMS.registerSimpleBlockItem(MACHINE_CABLE);
    public static final DeferredItem<BlockItem> MACHINE_CIRCUIT_BOARD_0_ITEM =
            ITEMS.registerSimpleBlockItem(MACHINE_CIRCUIT_BOARD_0);
    public static final DeferredItem<BlockItem> MACHINE_CIRCUIT_BOARD_1_ITEM =
            ITEMS.registerSimpleBlockItem(MACHINE_CIRCUIT_BOARD_1);
    public static final DeferredItem<BlockItem> MACHINE_CIRCUIT_BOARD_2_ITEM =
            ITEMS.registerSimpleBlockItem(MACHINE_CIRCUIT_BOARD_2);

    // ---- Features ----
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, DesertOfTheReal.MODID);

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> SURFACE_DECORATION =
            FEATURES.register("surface_decoration",
                    () -> new SurfaceDecorationFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CRATER =
            FEATURES.register("crater",
                    () -> new CraterFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> RUINED_BUILDING =
            FEATURES.register("ruined_building",
                    () -> new RuinedBuildingFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> TUNNEL_ENTRANCE =
            FEATURES.register("tunnel_entrance",
                    () -> new TunnelEntranceFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> TUNNEL_NETWORK =
            FEATURES.register("tunnel_network",
                    () -> new TunnelNetworkFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CITY_BUILDINGS =
            FEATURES.register("city_buildings",
                    () -> new CityFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> POD_STRUCTURES =
            FEATURES.register("pod_structures",
                    () -> new PodStructuresFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> POD_SURFACE =
            FEATURES.register("pod_surface",
                    () -> new PodSurfaceFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> OCEAN_FILL =
            FEATURES.register("ocean_fill",
                    () -> new OceanFillFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> POD_TOWERS =
            FEATURES.register("pod_towers",
                    () -> new PodTowerFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> VERTICAL_SHAFT =
            FEATURES.register("vertical_shaft",
                    () -> new VerticalShaftFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CABLE_NETWORK =
            FEATURES.register("cable_network",
                    () -> new CableNetworkFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> MACHINE_PYLON =
            FEATURES.register("machine_pylon",
                    () -> new MachinePylonFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> TUNNEL_SYSTEM =
            FEATURES.register("tunnel_system",
                    () -> new TunnelSystemFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> MEGA_POD_TOWER =
            FEATURES.register("mega_pod_tower",
                    () -> new MegaPodTowerFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> MACHINE_CITY_STRUCT =
            FEATURES.register("machine_city_struct",
                    () -> new MachineCityFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> UNDERGROUND_POCKET =
            FEATURES.register("underground_pocket",
                    () -> new UndergroundPocketFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> MACHINE_CITY_BIOME =
            FEATURES.register("machine_city_biome",
                    () -> new MachineCityBiomeFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> SURFACE_VARIETY =
            FEATURES.register("surface_variety",
                    () -> new SurfaceVarietyFeature(NoneFeatureConfiguration.CODEC));

    // ── NEW FEATURES ───────────────────────────────────────────────────────

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> MACHINE_CITY_CLUSTER =
            FEATURES.register("machine_city_cluster",
                    () -> new MachineCityClusterFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> POD_CLUSTER =
            FEATURES.register("pod_cluster",
                    () -> new PodClusterFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CAVE_LUSH_DECO =
            FEATURES.register("cave_lush_deco",
                    () -> new LushRemnantFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CAVE_DEEP_DARK_DECO =
            FEATURES.register("cave_deep_dark_deco",
                    () -> new DeepDarkRemnantFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CAVE_MACHINE_ROOTS_DECO =
            FEATURES.register("cave_machine_roots_deco",
                    () -> new MachineRootsFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CAVE_POD_UNDERBELLY_DECO =
            FEATURES.register("cave_pod_underbelly_deco",
                    () -> new PodUnderbellyFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CAVE_VOID_DEEP_DECO =
            FEATURES.register("cave_void_deep_deco",
                    () -> new VoidDeepFeature(NoneFeatureConfiguration.CODEC));

    // ── BIOME SOURCE CODEC ─────────────────────────────────────────────────
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, DesertOfTheReal.MODID);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<VoronoiBiomeSource>> VORONOI_SOURCE =
            BIOME_SOURCES.register("voronoi", () -> VoronoiBiomeSource.CODEC);

    public static void init(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        BIOME_SOURCES.register(bus);
    }
}
