/**
 * @author  ArcAnc, MelonVRneu, DarkgreenWorld, Panicnot42, FerreusVeritas
 * Created at: 07.08.2024
 * Copyright (c) 2024-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.savedData;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.panicnot42.warp_book.Database;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public class DeathSavedData extends SavedData
{
    private static final Codec<DeathSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().optionalFieldOf(Database.SAVED_DATA_INFO_LIST, List.of())
                    .forGetter(data -> data.POSITIONS.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList())
    ).apply(instance, entries ->
    {
        DeathSavedData data = new DeathSavedData();
        entries.forEach(entry -> data.POSITIONS.putIfAbsent(entry.uuid(), entry.pos()));
        return data;
    }));

    private static final SavedDataType<DeathSavedData> TYPE = new SavedDataType<>(
            Database.SAVED_DATA_FILE_NAME,
            DeathSavedData::new,
            CODEC,
            null);

    public final Object2ObjectLinkedOpenHashMap<UUID, GlobalPos> POSITIONS = new Object2ObjectLinkedOpenHashMap<>();

    public DeathSavedData()
    {
        setDirty();
    }

    public static @NotNull DeathSavedData getInstance(@Nullable MinecraftServer server)
    {
       if (server == null)
           return new DeathSavedData();

       ServerLevel level = server.getLevel(Level.OVERWORLD);
       if (level == null)
           return new DeathSavedData();
       migrateLegacyFile(server, Database.SAVED_DATA_FILE_NAME);
       return level.getDataStorage().computeIfAbsent(TYPE);
    }

    // Moves pre-26.1 saved data from <world>/data/ to the overworld namespaced path
    static void migrateLegacyFile(@NotNull MinecraftServer server, @NotNull Identifier id)
    {
        Path root = server.getWorldPath(LevelResource.ROOT);
        Path legacy = root.resolve("data").resolve(id.toDebugFileName() + ".dat");
        Path target = id.withSuffix(".dat").resolveAgainst(DimensionType.getStorageFolder(Level.OVERWORLD, root).resolve("data"));
        if (Files.notExists(target) && Files.exists(legacy))
        {
            try
            {
                Files.createDirectories(target.getParent());
                Files.move(legacy, target);
            }
            catch (IOException e)
            {
                LogUtils.getLogger().warn("Could not migrate legacy saved data {} to {}", legacy, target, e);
            }
        }
    }

    public void removeDeath(@NotNull UUID uuid)
    {
        if (POSITIONS.remove(uuid) != POSITIONS.defaultReturnValue())
        {
            POSITIONS.trim();
            setDirty();
        }
    }

    private record Entry(UUID uuid, GlobalPos pos)
    {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf(Database.SAVED_DATA_UUID).forGetter(Entry::uuid),
                GlobalPos.CODEC.fieldOf(Database.SAVED_DATA_POSITION).forGetter(Entry::pos)
        ).apply(instance, Entry::new));
    }
}
