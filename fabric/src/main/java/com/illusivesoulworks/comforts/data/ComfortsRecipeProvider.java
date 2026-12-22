package com.illusivesoulworks.comforts.data;

import com.illusivesoulworks.comforts.ComfortsConstants;
import com.illusivesoulworks.comforts.common.ComfortsRegistry;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class ComfortsRecipeProvider extends FabricRecipeProvider {

  public ComfortsRecipeProvider(FabricPackOutput output,
                                CompletableFuture<HolderLookup.Provider> registriesFuture) {
    super(output, registriesFuture);
  }

  @Override
  protected RecipeProvider createRecipeProvider(HolderLookup.Provider provider,
                                                BootstrapContext<Recipe<?>> recipes,
                                                BootstrapContext<Advancement> advancements) {
    return new Recipes(recipes, advancements);
  }

  public class Recipes extends RecipeProvider {

    private final RecipeOutput hammockEnabled;
    private final RecipeOutput sleepingBagEnabled;
    private final RecipeOutput ropesTagEnabled;

    protected Recipes(BootstrapContext<Recipe<?>> recipes,
                      BootstrapContext<Advancement> advancements) {
      super(recipes, advancements);
      this.hammockEnabled = withConditions(this.output, HammockEnabledCondition.INSTANCE);
      this.sleepingBagEnabled = withConditions(this.output, SleepingBagEnabledCondition.INSTANCE);
      this.ropesTagEnabled = withConditions(this.output, ResourceConditions.and(
          HammockEnabledCondition.INSTANCE, RopesTagCondition.INSTANCE));
    }

    @Override
    public void buildRecipes() {
      List<TagKey<Item>> dyes = List.of(
          ConventionalItemTags.WHITE_DYES,
          ConventionalItemTags.ORANGE_DYES,
          ConventionalItemTags.MAGENTA_DYES,
          ConventionalItemTags.LIGHT_BLUE_DYES,
          ConventionalItemTags.YELLOW_DYES,
          ConventionalItemTags.LIME_DYES,
          ConventionalItemTags.PINK_DYES,
          ConventionalItemTags.GRAY_DYES,
          ConventionalItemTags.LIGHT_GRAY_DYES,
          ConventionalItemTags.CYAN_DYES,
          ConventionalItemTags.PURPLE_DYES,
          ConventionalItemTags.BLUE_DYES,
          ConventionalItemTags.BROWN_DYES,
          ConventionalItemTags.GREEN_DYES,
          ConventionalItemTags.RED_DYES,
          ConventionalItemTags.BLACK_DYES
      );
      List<Item> hammocks = ComfortsRegistry.HAMMOCKS.values().stream()
          .map(blockRegistryObject -> blockRegistryObject.get().asItem()).toList();
      List<Item> sleepingBags = ComfortsRegistry.SLEEPING_BAGS.values().stream()
          .map(blockRegistryObject -> blockRegistryObject.get().asItem()).toList();

      // MC 26.2: individual Items.*_WOOL constants were replaced by a single
      // Items.WOOL ColorCollection; asList() preserves DyeColor enum order (white..black).
      List<Item> wool = Items.WOOL.asList();

      for (int i = 0; i < wool.size(); i++) {
        sleepingBag(sleepingBags.get(i), wool.get(i));
        hammock(hammocks.get(i), wool.get(i));
      }
      colorWithDye(this.hammockEnabled, dyes, hammocks, "comforts:hammock");
      colorWithDye(this.sleepingBagEnabled, dyes, sleepingBags, "comforts:sleeping_bag");
      Item ropeAndNail = ComfortsRegistry.ROPE_AND_NAIL_ITEM.get();

      this.shaped(RecipeCategory.DECORATIONS, ropeAndNail, 2)
          .define('A', ConventionalItemTags.STRINGS)
          .define('X', ConventionalItemTags.IRON_INGOTS)
          .pattern("AA ")
          .pattern("AX ")
          .pattern("  A")
          .group("comforts:rope_and_nail")
          .unlockedBy("has_iron_ingot", has(ConventionalItemTags.IRON_INGOTS))
          .save(this.hammockEnabled);

      this.shapeless(RecipeCategory.DECORATIONS, ropeAndNail, 2)
          .requires(ConventionalItemTags.IRON_INGOTS)
          .requires(ConventionalItemTags.ROPES)
          .group("comforts:rope_and_nail")
          .unlockedBy("has_iron_ingot", has(ConventionalItemTags.IRON_INGOTS))
          .save(this.ropesTagEnabled,
                ComfortsConstants.MOD_ID + ":shapeless_" + getItemName(ropeAndNail));
    }

    protected void colorWithDye(RecipeOutput recipeOutput, List<TagKey<Item>> dyes,
                                List<Item> dyeables, String group) {

      for (int i = 0; i < dyes.size(); i++) {
        TagKey<Item> dye = dyes.get(i);
        Item item = dyeables.get(i);
        this.shapeless(RecipeCategory.BUILDING_BLOCKS, item)
            .requires(dye)
            .requires(Ingredient.of(
                dyeables.stream().filter(dyeable -> !dyeable.equals(item))))
            .group(group)
            .unlockedBy("has_needed_dye", has(dye))
            .save(recipeOutput, ComfortsConstants.MOD_ID + ":dye_" + getItemName(item));
      }
    }

    protected void sleepingBag(ItemLike pBed, ItemLike pWool) {
      this.shaped(RecipeCategory.DECORATIONS, pBed)
          .define('#', pWool)
          .pattern(" # ")
          .pattern(" # ")
          .pattern(" # ")
          .group("comforts:sleeping_bag")
          .unlockedBy(getHasName(pWool), has(pWool))
          .save(this.sleepingBagEnabled);
    }

    protected void hammock(ItemLike pBed, ItemLike pWool) {
      this.shaped(RecipeCategory.DECORATIONS, pBed)
          .define('#', pWool)
          .define('S', ConventionalItemTags.STRINGS)
          .define('X', ConventionalItemTags.WOODEN_RODS)
          .pattern(" X ")
          .pattern("S#S")
          .pattern(" X ")
          .group("comforts:hammock")
          .unlockedBy(getHasName(pWool), has(pWool))
          .save(this.hammockEnabled);
    }
  }

  @Override
  public String getName() {
    return ComfortsConstants.MOD_ID;
  }
}
