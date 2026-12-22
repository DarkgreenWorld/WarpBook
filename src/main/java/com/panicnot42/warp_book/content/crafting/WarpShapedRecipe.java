/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2016-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.crafting;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.item.WarpBookItem;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Extends minecraft:crafting_shaped with the rules that the static helpers below share across recipes
public class WarpShapedRecipe extends ShapedRecipe
{
	public final Optional<Boolean> warpingPotionTest;
	private final Optional<Boolean> deathPagesEnabled;
	private @Nullable NonNullList<Ingredient> shownIngredients;

	// Wraps the recipe that Registration.RecipeSerializerRegistry read with the vanilla serializer
	public WarpShapedRecipe(ShapedRecipe recipe, Optional<Boolean> warpingPotionTest, Optional<Boolean> deathPagesEnabled)
	{
		super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), recipe.getResultItem(null), recipe.showNotification());
		this.warpingPotionTest = warpingPotionTest;
		this.deathPagesEnabled = deathPagesEnabled;
	}

	@Override
	public boolean matches(@NotNull CraftingContainer container, @NotNull Level level)
	{
		return isEnabled() && super.matches(container, level) && onlyWarpingPotions(container);
	}

	// A warp book ingredient passes its pages to the BlockEntityTag of the warp lectern item
	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingContainer container, @NotNull RegistryAccess registries)
	{
		ItemStack result = super.assemble(container, registries);
		for (int i = 0; i < container.getContainerSize(); i++)
		{
			ItemStack book = container.getItem(i);
			if (book.getItem() instanceof WarpBookItem)
			{
				ItemStack pages = new ItemStack(Registration.ItemRegistry.WARP_BOOK.get());
				WarpBookItem.setWarpBookContent(pages, WarpBookItem.getContent(book));
				result.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG).put(Database.TAG_BOOK, pages.save(new CompoundTag()));
			}
		}
		return result;
	}

	// Built on first use because building it during recipe loading would cache unbound tags
	@Override
	public @NotNull NonNullList<Ingredient> getIngredients()
	{
		if (shownIngredients == null)
			shownIngredients = showWarpingPotions(super.getIngredients());
		return shownIngredients;
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingContainer container)
	{
		return remainingItems(super.getRemainingItems(container), container);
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
	public @NotNull RecipeSerializer<?> getSerializer()
	{
		return Registration.RecipeSerializerRegistry.SHAPED.get();
	}

	// A recipe marked with warping_potion_test only works while WARPING_POTION_TEST has that value
	static boolean isActive(Optional<Boolean> warpingPotionTest)
	{
		return warpingPotionTest.map(test -> test == Database.WARPING_POTION_TEST).orElse(true);
	}

	// Any potion in these recipes must be the warping one because JSON cannot ask for a potion type
	static boolean onlyWarpingPotions(CraftingContainer container)
	{
		for (int i = 0; i < container.getContainerSize(); i++)
		{
			ItemStack stack = container.getItem(i);
			if (stack.is(Items.POTION) && PotionUtils.getPotion(stack) != Registration.PotionRegistry.WARPING.get())
				return false;
		}
		return true;
	}

	// Recipe viewers show this instead of an uncraftable potion since matching only compares the item
	static NonNullList<Ingredient> showWarpingPotions(NonNullList<Ingredient> ingredients)
	{
		ItemStack potion = PotionUtils.setPotion(new ItemStack(Items.POTION), Registration.PotionRegistry.WARPING.get());
		NonNullList<Ingredient> shown = NonNullList.withSize(ingredients.size(), Ingredient.EMPTY);
		for (int i = 0; i < ingredients.size(); i++)
			shown.set(i, ingredients.get(i).test(potion) ? Ingredient.of(potion) : ingredients.get(i));
		return shown;
	}

	// Potions leave a bottle like honey does and warp books return their deathly pages
	static NonNullList<ItemStack> remainingItems(NonNullList<ItemStack> remaining, CraftingContainer container)
	{
		for (int i = 0; i < container.getContainerSize(); i++)
		{
			ItemStack stack = container.getItem(i);
			int respawns = WarpBookItem.getRespawnsLeft(stack);
			if (stack.is(Items.POTION))
				remaining.set(i, new ItemStack(Items.GLASS_BOTTLE));
			else if (respawns > 0)
				remaining.set(i, new ItemStack(Registration.ItemRegistry.WARP_PAGE_ITEM_DEATHLY.get(), respawns));
		}
		return remaining;
	}
}
