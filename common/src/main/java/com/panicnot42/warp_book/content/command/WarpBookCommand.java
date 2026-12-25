/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.30
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.savedData.WaypointSavedData;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

// Operator commands for the named waypoints and the hyper warp pages that point to them
public class WarpBookCommand
{
    private static final SuggestionProvider<CommandSourceStack> WAYPOINT_NAMES = SuggestionProviders.serverOnly(
            (server, context, builder) -> SuggestionContext.suggest(WaypointSavedData.getInstance(server).WAYPOINTS.keySet(), builder));

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher)
    {
        dispatcher.register(Commands.literal("warpbook").
                requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).
                then(Commands.literal("waypoint").
                        then(Commands.literal("add").
                                then(Commands.argument("name", StringArgument.string()).
                                        then(Commands.argument("x", IntegerArgument.integer()).
                                                then(Commands.argument("y", IntegerArgument.integer()).
                                                        then(Commands.argument("z", IntegerArgument.integer()).
                                                                then(Commands.argument("dimension", DimensionArgument.dimension()).
                                                                        then(Commands.argument("description", StringArgument.greedyString()).
                                                                                executes(WarpBookCommand::addWaypoint)))))))).
                        then(Commands.literal("delete").
                                then(Commands.argument("name", StringArgument.string()).
                                        suggests(WAYPOINT_NAMES).
                                        executes(WarpBookCommand::deleteWaypoint))).
                        then(Commands.literal("list").
                                executes(context -> listWaypoints(context.getSource(), 0)).
                                then(Commands.argument("page", IntegerArgument.integer(0)).
                                        executes(context -> listWaypoints(context.getSource(), IntegerArgument.getInteger(context, "page")))))).
                then(Commands.literal("give").
                        then(Commands.argument("name", StringArgument.string()).
                                suggests(WAYPOINT_NAMES).
                                executes(context -> giveHyperPage(context, context.getSource().getPlayer())).
                                then(Commands.argument("player", EntityArgument.player()).
                                        executes(context -> giveHyperPage(context, EntityArgument.getPlayer(context, "player")))))));
    }

    private static int addWaypoint(@NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException
    {
        BlockPos pos = new BlockPos(IntegerArgument.getInteger(context, "x"), IntegerArgument.getInteger(context, "y"), IntegerArgument.getInteger(context, "z"));
        GlobalPos target = GlobalPos.of(DimensionArgument.getDimension(context, "dimension").dimension(), pos);
        WaypointSavedData data = WaypointSavedData.getInstance(context.getSource().getServer());
        data.WAYPOINTS.put(StringArgument.getString(context, "name"), new WaypointSavedData.Waypoint(target, StringArgument.getString(context, "description")));
        data.setDirty();
        context.getSource().sendSuccess(() -> Component.translatable(Database.HELP_WAYPOINT_CREATED), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int deleteWaypoint(@NotNull CommandContext<CommandSourceStack> context)
    {
        String name = StringArgument.getString(context, "name");
        WaypointSavedData data = WaypointSavedData.getInstance(context.getSource().getServer());
        if (data.WAYPOINTS.remove(name) == null)
        {
            context.getSource().sendFailure(Component.translatable(Database.HELP_NOT_A_WAYPOINT, name));
            return 0;
        }
        data.setDirty();
        context.getSource().sendSuccess(() -> Component.translatable(Database.HELP_WAYPOINT_DELETE), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int listWaypoints(@NotNull CommandSourceStack source, int page)
    {
        Map<String, WaypointSavedData.Waypoint> waypoints = WaypointSavedData.getInstance(source.getServer()).WAYPOINTS;
        if (waypoints.isEmpty())
        {
            source.sendFailure(Component.translatable(Database.HELP_NO_WAYPOINTS_FOUND));
            return 0;
        }

        Component header = Component.translatable(Database.HELP_WAYPOINT_LIST_PAGE, page);
        source.sendSuccess(() -> header, false);
        waypoints.entrySet().stream().
                skip((long) page * Database.WAYPOINTS_PER_LIST_PAGE).
                limit(Database.WAYPOINTS_PER_LIST_PAGE).
                forEach(entry ->
                {
                    GlobalPos pos = entry.getValue().pos();
                    source.sendSuccess(() -> Component.translatable(Database.HELP_WAYPOINT_LIST_ENTRY,
                            entry.getKey(),
                            pos.pos().getX(),
                            pos.pos().getY(),
                            pos.pos().getZ(),
                            pos.dimension().identifier().toString(),
                            entry.getValue().description()), false);
                });
        source.sendSuccess(() -> header, false);
        return Command.SINGLE_SUCCESS;
    }

    private static int giveHyperPage(@NotNull CommandContext<CommandSourceStack> context, @Nullable ServerPlayer player)
    {
        String name = StringArgument.getString(context, "name");
        if (player == null)
        {
            context.getSource().sendFailure(Component.translatable(Database.HELP_NO_PLAYER_SPECIFIED));
            return 0;
        }
        if (!WaypointSavedData.getInstance(context.getSource().getServer()).WAYPOINTS.containsKey(name))
        {
            context.getSource().sendFailure(Component.translatable(Database.HELP_WAYPOINT_DOES_NOT_EXIST, name));
            return 0;
        }

        ItemStack page = new ItemStack(Registration.ItemRegistry.WARP_PAGE_ITEM_HYPER.get());
        page.set(Registration.DataComponentRegistry.TARGET_WAYPOINT.get(), name);
        if (!player.addItem(page))
            player.drop(page, false, Prediction.SERVER_ONLY);
        return Command.SINGLE_SUCCESS;
    }
}
