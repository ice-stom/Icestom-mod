package io.gitlab.icestom.mod.export_worker;

import net.hollowcube.polar.AnvilPolar;
import net.hollowcube.polar.ChunkSelector;
import net.hollowcube.polar.PolarLoader;
import net.hollowcube.polar.PolarWorld;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.Section;
import net.minestom.server.instance.anvil.AnvilLoader;
import net.minestom.server.world.DimensionType;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CulledAnvilPolar {

    public static @NotNull PolarWorld anvilToPolar(@NotNull Path path, @NotNull ChunkSelector selector) throws IOException {
        return anvilToPolar(path, -4, 19, selector);
    }

    public static @NotNull PolarWorld anvilToPolar(@NotNull Path path, int minSection, int maxSection) throws IOException {
        return anvilToPolar(path, minSection, maxSection, ChunkSelector.all());
    }

    public static @NotNull PolarWorld anvilToPolar(@NotNull Path path, int minSection, int maxSection, @NotNull ChunkSelector selector) throws IOException {
        final Instance instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD); // Empty instance, never registered
        final AnvilLoader anvilLoader = new AnvilLoader(path);

        var anvilChunks = new ArrayList<Chunk>();
        try (var files = Files.walk(path.resolve("region"), 1)) {
            for (var regionFile : files.toList()) {
                if (!regionFile.getFileName().toString().endsWith(".mca")) continue;

                var nameParts = regionFile.getFileName().toString().split("\\.");
                var regionX = Integer.parseInt(nameParts[1]);
                var regionZ = Integer.parseInt(nameParts[2]);

                anvilChunks.addAll(readAnvilChunks(instance, anvilLoader, regionX, regionZ, minSection, maxSection, selector));
            }
        }

        var world = new PolarWorld(
                PolarWorld.LATEST_VERSION,
                MinecraftServer.DATA_VERSION,
                PolarWorld.DEFAULT_COMPRESSION,
                (byte) minSection, (byte) maxSection,
                new byte[0],
                List.of()
        );
        var polarLoader = new PolarLoader(world);
        polarLoader.saveChunks(anvilChunks);

        return world;
    }

    private static @NotNull List<Chunk> readAnvilChunks(@NotNull Instance instance, @NotNull AnvilLoader anvilLoader, int regionX, int regionZ, int minSection, int maxSection, @NotNull ChunkSelector selector) throws IOException {
        var chunks = new ArrayList<Chunk>();
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                int chunkX = x + (regionX * 32);
                int chunkZ = z + (regionZ * 32);

                if (!selector.test(chunkX, chunkZ)) continue;

                var chunk = anvilLoader.loadChunk(instance, chunkX, chunkZ);
                if (chunk == null || isEmpty(chunk)) continue;

                chunks.add(chunk);
            }
        }
        return chunks;
    }

    private static boolean isEmpty(@NotNull Chunk chunk) {
        for (Section section : chunk.getSections()) {
            if (section.blockPalette().count() > 0) return false;
        }
        return true;
    }
}
