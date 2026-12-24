/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.10
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

// minecraft:crafting_shapeless with the same shared rules as WarpShapedRecipe
public class WarpShapelessRecipe implements CraftingRecipe
{
	public static final MapCodec<WarpShapelessRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("group", "").forGetter(WarpShapelessRecipe::group),
			CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(WarpShapelessRecipe::category),
			ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
			Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
			Codec.BOOL.optionalFieldOf("warping_potion_test").forGetter(recipe -> recipe.warpingPotionTest)
	).apply(instance, WarpShapelessRecipe::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, WarpShapelessRecipe> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, WarpShapelessRecipe::group,
			CraftingBookCategory.STREAM_CODEC, WarpShapelessRecipe::category,
			ItemStack.STREAM_CODEC, recipe -> recipe.result,
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), recipe -> recipe.ingredients,
			ByteBufCodecs.optional(ByteBufCodecs.BOOL), recipe -> recipe.warpingPotionTest,
			WarpShapelessRecipe::new);

	private final String group;
	private final CraftingBookCategory category;
	private final ItemStack result;
	private final List<Ingredient> ingredients;
	private final Optional<Boolean> warpingPotionTest;
	private @Nullable PlacementInfo placementInfo;

	public WarpShapelessRecipe(String group, CraftingBookCategory category, ItemStack result, List<Ingredient> ingredients, Optional<Boolean> warpingPotionTest)
	{
		this.group = group;
		this.category = category;
		this.result = result;
		this.ingredients = ingredients;
		this.warpingPotionTest = warpingPotionTest;
	}

	@Override
	public @NotNull String group()
	{
		return group;
	}

	@Override
	public @NotNull CraftingBookCategory category()
	{
		return category;
	}

	@Override
	public @NotNull PlacementInfo placementInfo()
	{
		if (placementInfo == null)
			placementInfo = PlacementInfo.create(ingredients);
		return placementInfo;
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level)
	{
		if (!WarpShapedRecipe.isActive(warpingPotionTest) || input.ingredientCount() != ingredients.size())
			return false;
		boolean matched = input.size() == 1 && ingredients.size() == 1
				? ingredients.getFirst().test(input.getItem(0))
				: input.stackedContents().canCraft(this, null);
		return matched && WarpShapedRecipe.onlyWarpingPotions(input);
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries)
	{
		return result.copy();
	}

	@Override
	public @NotNull List<RecipeDisplay> display()
	{
		return List.of(new ShapelessCraftingRecipeDisplay(
				ingredients.stream().map(WarpShapedRecipe::displayIngredient).toList(),
				new SlotDisplay.ItemStackSlotDisplay(result),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input)
	{
		return WarpShapedRecipe.remainingItems(CraftingRecipe.super.getRemainingItems(input), input);
	}

	@Override
	public boolean isSpecial()
	{
		return !WarpShapedRecipe.isActive(warpingPotionTest);
	}

	@Override
	public @NotNull RecipeSerializer<WarpShapelessRecipe> getSerializer()
	{
		return Registration.RecipeSerializerRegistry.SHAPELESS.get();
	}
}
