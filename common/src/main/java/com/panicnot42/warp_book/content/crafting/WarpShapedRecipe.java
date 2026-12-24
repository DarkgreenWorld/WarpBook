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
import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.item.WarpBookItem;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

// Extends minecraft:crafting_shaped with the rules that the static helpers below share across recipes
public class WarpShapedRecipe extends ShapedRecipe
{
	public static final MapCodec<WarpShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::group),
			CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapedRecipe::category),
			ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
			ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
			Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(ShapedRecipe::showNotification),
			Codec.BOOL.optionalFieldOf("warping_potion_test").forGetter(recipe -> recipe.warpingPotionTest),
			Codec.BOOL.optionalFieldOf("death_pages_enabled").forGetter(recipe -> recipe.deathPagesEnabled)
	).apply(instance, WarpShapedRecipe::new));

	// Only the server gates death pages so the client copy of the recipe omits death_pages_enabled
	public static final StreamCodec<RegistryFriendlyByteBuf, WarpShapedRecipe> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, ShapedRecipe::group,
			CraftingBookCategory.STREAM_CODEC, ShapedRecipe::category,
			ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
			ItemStack.STREAM_CODEC, recipe -> recipe.result,
			ByteBufCodecs.BOOL, ShapedRecipe::showNotification,
			ByteBufCodecs.optional(ByteBufCodecs.BOOL), recipe -> recipe.warpingPotionTest,
			(group, category, pattern, result, showNotification, warpingPotionTest) ->
					new WarpShapedRecipe(group, category, pattern, result, showNotification, warpingPotionTest, Optional.empty()));

	private final ShapedRecipePattern pattern;
	private final ItemStack result;
	private final Optional<Boolean> warpingPotionTest;
	private final Optional<Boolean> deathPagesEnabled;

	public WarpShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result, boolean showNotification, Optional<Boolean> warpingPotionTest, Optional<Boolean> deathPagesEnabled)
	{
		super(group, category, pattern, result, showNotification);
		this.pattern = pattern;
		this.result = result;
		this.warpingPotionTest = warpingPotionTest;
		this.deathPagesEnabled = deathPagesEnabled;
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level)
	{
		return isEnabled() && super.matches(input, level) && onlyWarpingPotions(input);
	}

	// A warp book ingredient carries its pages over to the result
	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries)
	{
		ItemStack result = super.assemble(input, registries);
		for (int i = 0; i < input.size(); i++)
		{
			ItemStack book = input.getItem(i);
			if (book.getItem() instanceof WarpBookItem)
				result.set(DataComponents.CONTAINER, WarpBookItem.getContent(book));
		}
		return result;
	}

	@Override
	public @NotNull List<RecipeDisplay> display()
	{
		return List.of(new ShapedCraftingRecipeDisplay(
				pattern.width(),
				pattern.height(),
				pattern.ingredients().stream().map(ingredient -> ingredient.map(WarpShapedRecipe::displayIngredient).orElse(SlotDisplay.Empty.INSTANCE)).toList(),
				new SlotDisplay.ItemStackSlotDisplay(result),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input)
	{
		return remainingItems(super.getRemainingItems(input), input);
	}

	// Keeps a recipe that a switch turns off out of the recipe book
	@Override
	public boolean isSpecial()
	{
		return !isEnabled();
	}

	// A recipe marked with death_pages_enabled only works while deathPagesEnabled has that value
	private boolean isEnabled()
	{
		return isActive(warpingPotionTest) && deathPagesEnabled.map(enabled -> enabled == Database.deathPagesEnabled).orElse(true);
	}

	@Override
	public @NotNull RecipeSerializer<WarpShapedRecipe> getSerializer()
	{
		return Registration.RecipeSerializerRegistry.SHAPED.get();
	}

	// A recipe marked with warping_potion_test only works while WARPING_POTION_TEST has that value
	static boolean isActive(Optional<Boolean> warpingPotionTest)
	{
		return warpingPotionTest.map(test -> test == Database.WARPING_POTION_TEST).orElse(true);
	}

	// Any potion in these recipes must be the warping one because JSON cannot ask for a potion type
	static boolean onlyWarpingPotions(CraftingInput input)
	{
		for (int i = 0; i < input.size(); i++)
		{
			ItemStack stack = input.getItem(i);
			if (stack.is(Items.POTION) && !stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(BuiltInRegistries.POTION.wrapAsHolder(Registration.PotionRegistry.WARPING.get())))
				return false;
		}
		return true;
	}

	// The recipe book shows the warping potion because a plain potion ingredient appears uncraftable
	static SlotDisplay displayIngredient(Ingredient ingredient)
	{
		if (ingredient.test(new ItemStack(Items.POTION)))
			return new SlotDisplay.ItemStackSlotDisplay(PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(Registration.PotionRegistry.WARPING.get())));
		return ingredient.display();
	}

	// Potions leave a bottle like honey does and warp books return their deathly pages
	static NonNullList<ItemStack> remainingItems(NonNullList<ItemStack> remaining, CraftingInput input)
	{
		for (int i = 0; i < input.size(); i++)
		{
			ItemStack stack = input.getItem(i);
			int respawns = WarpBookItem.getRespawnsLeft(stack);
			if (stack.is(Items.POTION))
				remaining.set(i, new ItemStack(Items.GLASS_BOTTLE));
			else if (respawns > 0)
				remaining.set(i, new ItemStack(Registration.ItemRegistry.WARP_PAGE_ITEM_DEATHLY.get(), respawns));
		}
		return remaining;
	}
}
