package dev.skiddy.util.world;

import dev.skiddy.mixin.CountPlacementModifierAccessor;
import dev.skiddy.mixin.HeightRangePlacementModifierAccessor;
import dev.skiddy.mixin.RarityFilterPlacementModifierAccessor;
import dev.skiddy.render.color.Color;
import dev.skiddy.util.OreEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.registry.BuiltinRegistries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper.Impl;
import net.minecraft.registry.RegistryWrapper.WrapperLookup;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.util.math.intprovider.ConstantIntProvider;
import net.minecraft.util.math.intprovider.IntProvider;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.gen.HeightContext;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.feature.OrePlacedFeatures;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.ScatteredOreFeature;
import net.minecraft.world.gen.feature.util.PlacedFeatureIndexer;
import net.minecraft.world.gen.feature.util.PlacedFeatureIndexer.IndexedFeatures;
import net.minecraft.world.gen.heightprovider.HeightProvider;
import net.minecraft.world.gen.placementmodifier.CountPlacementModifier;
import net.minecraft.world.gen.placementmodifier.HeightRangePlacementModifier;
import net.minecraft.world.gen.placementmodifier.PlacementModifier;
import net.minecraft.world.gen.placementmodifier.RarityFilterPlacementModifier;

public class OrePlacement {
   public static final List<OreEntry> ORES = Arrays.asList(
      new OreEntry("Coal Ore", new Color(47, 44, 54), Blocks.COAL_ORE),
      new OreEntry("Iron Ore", new Color(236, 173, 119), Blocks.IRON_ORE),
      new OreEntry("Gold Ore", new Color(247, 229, 30), Blocks.GOLD_ORE),
      new OreEntry("Diamond Ore", new Color(33, 244, 255), Blocks.DIAMOND_ORE),
      new OreEntry("Emerald Ore", new Color(27, 209, 45), Blocks.EMERALD_ORE),
      new OreEntry("Lapis Ore", new Color(8, 26, 189), Blocks.LAPIS_ORE),
      new OreEntry("Redstone Ore", new Color(245, 7, 23), Blocks.REDSTONE_ORE),
      new OreEntry("Copper Ore", new Color(239, 151, 0), Blocks.COPPER_ORE),
      new OreEntry("Nether Gold Ore", new Color(255, 200, 0), Blocks.NETHER_GOLD_ORE),
      new OreEntry("Ancient Debris", new Color(130, 98, 83), Blocks.ANCIENT_DEBRIS),
      new OreEntry("Nether Quartz Ore", new Color(230, 225, 215), Blocks.NETHER_QUARTZ_ORE)
   );
   public int step;
   public int index;
   public IntProvider count = ConstantIntProvider.create(1);
   public HeightProvider height;
   public HeightContext heightContext;
   public float rarity = 1.0F;
   public float discardOnAirChance;
   public int size;
   public Color color;
   public boolean scattered;

   private OrePlacement(PlacedFeature feature, int step, int index, Color color, int bottomY, int height) {
      this.step = step;
      this.index = index;
      this.color = color;
      this.heightContext = new HeightContext(null, HeightLimitView.create(bottomY, height));

      for (PlacementModifier modifier : feature.placementModifiers()) {
         if (modifier instanceof CountPlacementModifier) {
            this.count = ((CountPlacementModifierAccessor)modifier).getCount();
         } else if (modifier instanceof HeightRangePlacementModifier) {
            this.height = ((HeightRangePlacementModifierAccessor)modifier).getHeight();
         } else if (modifier instanceof RarityFilterPlacementModifier) {
            this.rarity = ((RarityFilterPlacementModifierAccessor)modifier).getChance();
         }
      }

      if (feature.feature().value().config() instanceof OreFeatureConfig oreConfig) {
         this.discardOnAirChance = oreConfig.discardOnAirChance;
         this.size = oreConfig.size;
         if (feature.feature().value().feature() instanceof ScatteredOreFeature) {
            this.scattered = true;
         }
      } else {
         throw new IllegalStateException("config for " + feature + "is not OreFeatureConfig.class");
      }
   }

   public static Map<RegistryKey<Biome>, List<OrePlacement>> byBiome() {
      WrapperLookup registries = BuiltinRegistries.createWrapperLookup();
      Impl<PlacedFeature> placedFeatures = registries.getOrThrow(RegistryKeys.PLACED_FEATURE);
      Map<RegistryKey<DimensionOptions>, DimensionOptions> dimensions = registries.getOrThrow(RegistryKeys.WORLD_PRESET)
         .getOrThrow(WorldPresets.DEFAULT)
         .value()
         .createDimensionsRegistryHolder()
         .dimensions();
      Map<RegistryKey<Biome>, List<OrePlacement>> result = new HashMap<>();
      List<RegistryEntry<Biome>> overworldBiomes = dimensions.get(DimensionOptions.OVERWORLD).chunkGenerator().getBiomeSource().getBiomes().stream().toList();
      List<IndexedFeatures> overworldFeatures = PlacedFeatureIndexer.collectIndexedFeatures(overworldBiomes, biome -> featuresOf(biome), true);
      Map<PlacedFeature, OrePlacement> overworldOres = new HashMap<>();
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_COAL_LOWER, 6, new Color(47, 44, 54), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_COAL_UPPER, 6, new Color(47, 44, 54), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_IRON_MIDDLE, 6, new Color(236, 173, 119), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_IRON_SMALL, 6, new Color(236, 173, 119), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_IRON_UPPER, 6, new Color(236, 173, 119), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_GOLD, 6, new Color(247, 229, 30), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_GOLD_LOWER, 6, new Color(247, 229, 30), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_GOLD_EXTRA, 6, new Color(247, 229, 30), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_REDSTONE, 6, new Color(245, 7, 23), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_REDSTONE_LOWER, 6, new Color(245, 7, 23), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_DIAMOND, 6, new Color(33, 244, 255), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_DIAMOND_BURIED, 6, new Color(33, 244, 255), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_DIAMOND_LARGE, 6, new Color(33, 244, 255), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_DIAMOND_MEDIUM, 6, new Color(33, 244, 255), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_LAPIS, 6, new Color(8, 26, 189), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_LAPIS_BURIED, 6, new Color(8, 26, 189), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_COPPER, 6, new Color(239, 151, 0), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_COPPER_LARGE, 6, new Color(239, 151, 0), -64, 384);
      register(overworldOres, overworldFeatures, placedFeatures, OrePlacedFeatures.ORE_EMERALD, 6, new Color(27, 209, 45), -64, 384);
      overworldBiomes.forEach(biome -> collect(result, overworldOres, (RegistryEntry<Biome>)biome));
      List<RegistryEntry<Biome>> netherBiomes = dimensions.get(DimensionOptions.NETHER).chunkGenerator().getBiomeSource().getBiomes().stream().toList();
      List<IndexedFeatures> netherFeatures = PlacedFeatureIndexer.collectIndexedFeatures(netherBiomes, biome -> featuresOf(biome), true);
      Map<PlacedFeature, OrePlacement> netherOres = new HashMap<>();
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_GOLD_NETHER, 7, new Color(255, 200, 0), 0, 128);
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_GOLD_DELTAS, 7, new Color(255, 200, 0), 0, 128);
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_DEBRIS_SMALL, 7, new Color(130, 98, 83), 0, 128);
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_ANCIENT_DEBRIS_LARGE, 7, new Color(130, 98, 83), 0, 128);
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_QUARTZ_NETHER, 7, new Color(230, 225, 215), 0, 128);
      register(netherOres, netherFeatures, placedFeatures, OrePlacedFeatures.ORE_QUARTZ_DELTAS, 7, new Color(230, 225, 215), 0, 128);
      netherBiomes.forEach(biome -> collect(result, netherOres, (RegistryEntry<Biome>)biome));
      return result;
   }

   private static void register(
      Map<PlacedFeature, OrePlacement> ores,
      List<IndexedFeatures> features,
      Impl<PlacedFeature> placedFeatures,
      RegistryKey<PlacedFeature> featureKey,
      int step,
      Color color,
      int bottomY,
      int height
   ) {
      try {
         PlacedFeature feature = placedFeatures.getOrThrow(featureKey).value();
         int index = features.get(step).indexMapping().applyAsInt(feature);
         OrePlacement placement = new OrePlacement(feature, step, index, color, bottomY, height);
         ores.put(feature, placement);
      } catch (Exception var11) {
      }
   }

   private static void collect(Map<RegistryKey<Biome>, List<OrePlacement>> result, Map<PlacedFeature, OrePlacement> ores, RegistryEntry<Biome> biome) {
      result.put(biome.getKey().get(), new ArrayList<>());
      biome.value()
         .getGenerationSettings()
         .getFeatures()
         .stream()
         .flatMap(RegistryEntryList::stream)
         .map(RegistryEntry::value)
         .filter(ores::containsKey)
         .forEach(feature -> addToBiome(result, biome, ores, feature));
   }

   private static void addToBiome(
      Map<RegistryKey<Biome>, List<OrePlacement>> result, RegistryEntry<Biome> biome, Map<PlacedFeature, OrePlacement> ores, PlacedFeature feature
   ) {
      result.get(biome.getKey().get()).add(ores.get(feature));
   }

   private static List<RegistryEntryList<PlacedFeature>> featuresOf(RegistryEntry<Biome> biome) {
      return biome.value().getGenerationSettings().getFeatures();
   }
}
