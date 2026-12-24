/**
 * @author DarkgreenWorld, Gemini Neon
 * Created at: 2026.12.24
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.NotNull;

public class WarpBrewingRecipe extends BrewingRecipe
{
	public static final MapCodec<WarpBrewingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			PotionIngredient.MAP_CODEC.fieldOf("input").forGetter(WarpBrewingRecipe::getInput),
			PotionIngredient.MAP_CODEC.fieldOf("reagent").forGetter(recipe -> recipe.rawReagent),
			ItemStackTemplate.CODEC.fieldOf("output").forGetter(WarpBrewingRecipe::getOutput)
	).apply(instance, WarpBrewingRecipe::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, WarpBrewingRecipe> STREAM_CODEC = StreamCodec.composite(
			PotionIngredient.STREAM_CODEC, WarpBrewingRecipe::getInput,
			PotionIngredient.STREAM_CODEC, recipe -> recipe.rawReagent,
			ItemStackTemplate.STREAM_CODEC, WarpBrewingRecipe::getOutput,
			WarpBrewingRecipe::new);

	private final PotionIngredient rawReagent;

	public WarpBrewingRecipe(PotionIngredient input, PotionIngredient reagent, ItemStackTemplate output)
	{
		super(input, reagent, output);
		this.rawReagent = reagent;
	}

	// Returns an existing vanilla reagent when disabled so ender pearls are not added to BREWING_REAGENTS
	@Override
	public @NotNull PotionIngredient getReagent()
	{
		return Database.WARPING_POTION_TEST ? super.getReagent() : PotionIngredient.of(Items.GUNPOWDER);
	}

	@Override
	public boolean matches(@NotNull BrewingInput input)
	{
		return Database.WARPING_POTION_TEST && super.matches(input);
	}

	@Override
	public @NotNull RecipeSerializer<BrewingRecipe> getSerializer()
	{
		@SuppressWarnings("unchecked")
		RecipeSerializer<BrewingRecipe> serializer = (RecipeSerializer<BrewingRecipe>) (RecipeSerializer<?>) Registration.RecipeSerializerRegistry.BREWING.get();
		return serializer;
	}
}
