/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.warps;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.content.savedData.WaypointSavedData;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

public class WarpHyper extends Warp
{
	@Override
	public Component getSubName(@NotNull ItemStack stack)
	{
		if (hasValidData(stack))
			return Component.literal(stack.getTag().getString(Database.TAG_TARGET_WAYPOINT));
		return Component.literal(unbound);
	}

	@Override
	public GlobalPos getWaypoint(@NotNull Player player, @NotNull ItemStack stack)
	{
		if (hasValidData(stack))
		{
			String name = stack.getTag().getString(Database.TAG_TARGET_WAYPOINT);
			WaypointSavedData.Waypoint waypoint = WaypointSavedData.getInstance(player.getServer()).WAYPOINTS.get(name);
			if (waypoint != null)
				return waypoint.pos();
			player.sendSystemMessage(Component.translatable(Database.HELP_WAYPOINT_DOES_NOT_EXIST, name));
		}
		else
		{
			player.sendSystemMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION));
		}
		return null;
	}

	@Override
	public boolean hasValidData(@NotNull ItemStack stack)
	{
		return stack.hasTag() && stack.getTag().contains(Database.TAG_TARGET_WAYPOINT);
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public WarpColors getColor()
	{
		return WarpColors.HYPER;
	}
}
