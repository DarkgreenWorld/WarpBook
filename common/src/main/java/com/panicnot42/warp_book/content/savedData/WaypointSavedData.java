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
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.TreeMap;

// The named waypoints that hyper warp pages point to
public class WaypointSavedData extends SavedData
{
    private static final Codec<Map<String, Waypoint>> CODEC = Codec.unboundedMap(Codec.STRING, Waypoint.CODEC);

    // Sorted by name so the pages of the waypoint list stay stable
    public final Map<String, Waypoint> WAYPOINTS = new TreeMap<>();

    public static @NotNull WaypointSavedData getInstance(@NotNull MinecraftServer server)
    {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(
                WaypointSavedData::new,
                (compoundTag, provider) -> WaypointSavedData.load(compoundTag),
                null), Database.SAVED_DATA_WAYPOINTS_FILE_NAME);
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries)
    {
        CODEC.encodeStart(NbtOps.INSTANCE, WAYPOINTS).ifSuccess(savedTag -> tag.put(Database.SAVED_DATA_WAYPOINTS, savedTag));
        return tag;
    }

    public static @NotNull WaypointSavedData load(@NotNull CompoundTag tag)
    {
        WaypointSavedData data = new WaypointSavedData();
        CODEC.parse(NbtOps.INSTANCE, tag.getCompound(Database.SAVED_DATA_WAYPOINTS)).ifSuccess(data.WAYPOINTS::putAll);
        return data;
    }

    public record Waypoint(GlobalPos pos, String description)
    {
        private static final Codec<Waypoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf(Database.SAVED_DATA_POSITION).forGetter(Waypoint::pos),
                Codec.STRING.fieldOf(Database.SAVED_DATA_DESCRIPTION).forGetter(Waypoint::description)
        ).apply(instance, Waypoint::new));
    }
}
