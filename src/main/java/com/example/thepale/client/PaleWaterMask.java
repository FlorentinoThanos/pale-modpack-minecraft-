package com.example.thepale.client;

import java.nio.ByteBuffer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/**
 * Which blocks around the camera really are open water at sea level, for the steam shader ({@link PaleSteam}). The
 * shader lets the water reflect the steam, and on its own it can only tell water from land by the depth buffer: a view
 * ray that stops at the sea's height. Land whose top is level with the sea (beaches, swamps, flat plains at Y 63 and
 * 64) stops there too, and came out as a mirror of the fog. This map settles it block by block near the camera;
 * further out, where the chunks aren't known, the shader goes by the depth alone, as before.
 *
 * <p>Texels: 0 unknown, 128 land, 255 water. Filled in a few chunks a frame, round and round, so new chunks and
 * changes show up within a second or so.
 */
final class PaleWaterMask {
    /** Blocks per side, centred on the camera: a little more than a 16-chunk render distance each way. */
    static final int SIZE = 512;
    private static final int CHUNKS = SIZE / 16;
    /** How far the camera may get from the map's centre before it is started again around the new spot. */
    private static final int RECENTER = 96;
    /** Chunks looked at per frame. */
    private static final int CHUNKS_PER_FRAME = 24;
    /** The sea fills up to this block (its surface is at Y 62.9). */
    private static final int SEA_BLOCK = 62;

    private static final byte UNKNOWN = 0;
    private static final byte LAND = (byte) 128;
    private static final byte WATER = (byte) 255;

    private static int texture;
    @Nullable
    private static ClientLevel level;
    /** The map's corner, in blocks (a chunk corner). */
    private static int originX;
    private static int originZ;
    private static int cursor;
    private static final ByteBuffer CHUNK = MemoryUtil.memAlloc(16 * 16);

    private PaleWaterMask() {}

    static int texture() {
        return texture;
    }

    static int originX() {
        return originX;
    }

    static int originZ() {
        return originZ;
    }

    /** Brings the map up to date for a camera here (render thread, before the steam is drawn). */
    static void update(ClientLevel current, double cameraX, double cameraZ) {
        int centerX = originX + SIZE / 2;
        int centerZ = originZ + SIZE / 2;
        if (texture == 0 || level != current
                || Math.abs(cameraX - centerX) > RECENTER || Math.abs(cameraZ - centerZ) > RECENTER) {
            level = current;
            originX = (((int) Math.floor(cameraX)) >> 4) * 16 - SIZE / 2;
            originZ = (((int) Math.floor(cameraZ)) >> 4) * 16 - SIZE / 2;
            cursor = 0;
            clear();
        }
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + PaleSteam.SCRATCH_UNIT);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousUnpack = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        try {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int n = 0; n < CHUNKS_PER_FRAME; n++) {
                int index = cursor;
                cursor = (cursor + 1) % (CHUNKS * CHUNKS);
                int ci = index % CHUNKS;
                int cj = index / CHUNKS;
                fillChunk(current, ci, cj, pos);
                int x = ci * 16;
                int z = cj * 16;
                PaleSteam.withPlainUnpacking(() ->
                        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x, z, 16, 16, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, CHUNK));
            }
        } finally {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, previousUnpack);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            GL13.glActiveTexture(previousUnit);
        }
    }

    /** Puts one chunk's 16 x 16 texels into {@link #CHUNK}: unknown if the chunk isn't loaded. */
    private static void fillChunk(ClientLevel current, int ci, int cj, BlockPos.MutableBlockPos pos) {
        int chunkX = (originX >> 4) + ci;
        int chunkZ = (originZ >> 4) + cj;
        LevelChunk chunk = (LevelChunk) current.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        CHUNK.clear();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                byte value = UNKNOWN;
                if (chunk != null && !chunk.isEmpty()) {
                    int bx = chunkX * 16 + x;
                    int bz = chunkZ * 16 + z;
                    boolean sea = chunk.getFluidState(pos.set(bx, SEA_BLOCK, bz)).is(FluidTags.WATER)
                            && !chunk.getFluidState(pos.set(bx, SEA_BLOCK + 1, bz)).is(FluidTags.WATER);
                    value = sea ? WATER : LAND;
                }
                CHUNK.put(z * 16 + x, value);
            }
        }
    }

    /** Makes the texture if need be, and sets every texel to unknown. */
    private static void clear() {
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + PaleSteam.SCRATCH_UNIT);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousUnpack = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        if (texture == 0) {
            texture = GL11.glGenTextures();
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        ByteBuffer zeros = MemoryUtil.memCalloc(SIZE * SIZE);
        try {
            PaleSteam.withPlainUnpacking(() -> {
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, SIZE, SIZE, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, zeros);
            });
        } finally {
            MemoryUtil.memFree(zeros);
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, previousUnpack);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        GL13.glActiveTexture(previousUnit);
    }

    /** The resources were reloaded or the level left: start over next time. */
    static void reset() {
        level = null;
    }
}
