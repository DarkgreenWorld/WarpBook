/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.30
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.savedData;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.panicnot42.warp_book.Database;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.TreeMap;

// The named waypoints that hyper warp pages point to
public class WaypointSavedData extends SavedData
{
    private static final Codec<WaypointSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Waypoint.CODEC).optionalFieldOf(Database.SAVED_DATA_WAYPOINTS, Map.of())
                    .forGetter(data -> data.WAYPOINTS)
    ).apply(instance, waypoints ->
    {
        WaypointSavedData data = new WaypointSavedData();
        data.WAYPOINTS.putAll(waypoints);
        return data;
    }));

    private static final SavedDataType<WaypointSavedData> TYPE = new SavedDataType<>(
            Database.SAVED_DATA_WAYPOINTS_FILE_NAME,
            WaypointSavedData::new,
            CODEC,
            null);

    // Sorted by name so the pages of the waypoint list stay stable
    public final Map<String, Waypoint> WAYPOINTS = new TreeMap<>();

    public static @NotNull WaypointSavedData getInstance(@NotNull MinecraftServer server)
    {
        DeathSavedData.migrateLegacyFile(server, Database.SAVED_DATA_WAYPOINTS_FILE_NAME);
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public record Waypoint(GlobalPos pos, String description)
    {
        private static final Codec<Waypoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf(Database.SAVED_DATA_POSITION).forGetter(Waypoint::pos),
                Codec.STRING.fieldOf(Database.SAVED_DATA_DESCRIPTION).forGetter(Waypoint::description)
        ).apply(instance, Waypoint::new));
    }
}
