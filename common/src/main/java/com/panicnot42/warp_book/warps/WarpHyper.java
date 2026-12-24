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
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class WarpHyper extends Warp
{

	@Override
	public Component getName(@NotNull Item.TooltipContext ctx, @NotNull ItemStack stack)
	{
		if (hasValidData(stack))
			return Component.literal(stack.get(Registration.DataComponentRegistry.TARGET_WAYPOINT.get()));
		return Component.literal(unbound);
	}

	@Override
	public GlobalPos getWaypoint(@NotNull Player player, @NotNull ItemStack stack)
	{
		if (hasValidData(stack))
		{
			String name = stack.get(Registration.DataComponentRegistry.TARGET_WAYPOINT.get());
			WaypointSavedData.Waypoint waypoint = WaypointSavedData.getInstance(player.level().getServer()).WAYPOINTS.get(name);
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
		return stack.has(Registration.DataComponentRegistry.TARGET_WAYPOINT.get());
	}

	@Override
	public WarpColors getColor()
	{
		return WarpColors.HYPER;
	}

}
