package org.PhasedGapple.hytalecrossplay;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Rotation3fc;
import com.hypixel.hytale.protocol.BlockIdMatcher;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.npc.INonPlayerCharacter;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import it.unimi.dsi.fastutil.Pair;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


public class TCPClient {
    private record SectionPosition(int x, int y, int z) {}
    private record BlockUpdate(int x, int y, int z, String block) {}

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread readerThread;
    private final Map<String, Pair<Ref<EntityStore>, INonPlayerCharacter>> players = new ConcurrentHashMap<>();

    public static final Map<String, String> BLOCK_MAPPING = Map.<String, String>ofEntries( // chatgpt got me partly covered, some stuff are mine most from gpt
            // Basic blocks
            Map.entry("minecraft:air", "Empty"),
            Map.entry("minecraft:stone", "Rock_Stone"),
            Map.entry("minecraft:cobblestone", "Rock_Stone_Cobble"),
            Map.entry("minecraft:bedrock", "Rock_Bedrock"),
            Map.entry("minecraft:stone_bricks", "Rock_Stone_Brick"),
            Map.entry("minecraft:mossy_stone_bricks", "Rock_Stone_Brick_Mossy"),
            Map.entry("minecraft:mossy_cobblestone", "Rock_Stone_Cobble_Mossy"),

            // Terrain
            Map.entry("minecraft:dirt", "Soil_Dirt"),
            Map.entry("minecraft:grass_block", "Soil_Grass"),
            Map.entry("minecraft:gravel", "Soil_Gravel"),
            Map.entry("minecraft:sand", "Soil_Sand"),
            Map.entry("minecraft:red_sand", "Soil_Sand_Red"),
            Map.entry("minecraft:clay", "Soil_Clay"),
            Map.entry("minecraft:mud", "Soil_Mud"),
            Map.entry("minecraft:snow_block", "Soil_Snow"),

            // Stone variants - likely not very accurate and it is incomplete.
            Map.entry("minecraft:deepslate", "Rock_Slate"),
            Map.entry("minecraft:cobbled_deepslate", "Rock_Slate_Cobble"),
            Map.entry("minecraft:polished_deepslate", "Rock_Slate"),
            Map.entry("minecraft:deepslate_bricks", "Rock_Slate_Cobble"),
            Map.entry("minecraft:deepslate_tiles", "Rock_Slate"),
            Map.entry("minecraft:calcite", "Rock_Calcite"),
            Map.entry("minecraft:sandstone", "Rock_Sandstone"),
            Map.entry("minecraft:red_sandstone", "Rock_Sandstone"),
            Map.entry("minecraft:obsidian", "Rock_Volcanic"),
            Map.entry("minecraft:crying_obsidian", "Rock_Volcanic"),
            Map.entry("minecraft:netherrack", "Rock_Volcanic"),
            Map.entry("minecraft:blackstone", "Rock_Volcanic"),
            Map.entry("minecraft:polished_blackstone", "Rock_Volcanic"),
            Map.entry("minecraft:basalt", "Rock_Basalt"),
            Map.entry("minecraft:smooth_basalt", "Rock_Basalt"),
            Map.entry("minecraft:end_stone", "Rock_Quartzite"),
            Map.entry("minecraft:end_stone_bricks", "Rock_Quartzite"),
            Map.entry("minecraft:prismarine", "Rock_Stone_Aqua"),
            Map.entry("minecraft:dark_prismarine", "Rock_Stone_Aqua"),

            // Terrain variants
            Map.entry("minecraft:mycelium", "Soil_Grass"),
            Map.entry("minecraft:packed_mud", "Soil_Mud"),
            Map.entry("minecraft:soul_sand", "Soil_Sand"),
            Map.entry("minecraft:snow", "Soil_Snow"),
            Map.entry("minecraft:powder_snow", "Soil_Snow"),

            // Sandstone variants
            Map.entry("minecraft:cut_sandstone", "Rock_Sandstone_Brick"),
            Map.entry("minecraft:smooth_sandstone", "Rock_Sandstone"),
            Map.entry("minecraft:chiseled_sandstone", "Rock_Sandstone"),
            Map.entry("minecraft:cut_red_sandstone", "Rock_Sandstone_Brick"),
            Map.entry("minecraft:smooth_red_sandstone", "Rock_Sandstone"),
            Map.entry("minecraft:chiseled_red_sandstone", "Rock_Sandstone"),

            // Wood
            Map.entry("minecraft:oak_log", "Wood_Oak_Log"),
            Map.entry("minecraft:oak_wood", "Wood_Oak_Log"),
            Map.entry("minecraft:stripped_oak_log", "Wood_Oak_Log"),
            Map.entry("minecraft:birch_log", "Wood_Birch_Log"),
            Map.entry("minecraft:birch_wood", "Wood_Birch_Log"),
            Map.entry("minecraft:stripped_birch_log", "Wood_Birch_Log"),
            Map.entry("minecraft:oak_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:birch_planks", "Wood_Birch_Plank"),
            Map.entry("minecraft:spruce_log", "Wood_Oak_Log"),
            Map.entry("minecraft:spruce_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:jungle_log", "Wood_Oak_Log"),
            Map.entry("minecraft:jungle_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:acacia_log", "Wood_Oak_Log"),
            Map.entry("minecraft:acacia_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:dark_oak_log", "Wood_Oak_Log"),
            Map.entry("minecraft:dark_oak_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:mangrove_log", "Wood_Oak_Log"),
            Map.entry("minecraft:mangrove_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:cherry_log", "Wood_Oak_Log"),
            Map.entry("minecraft:cherry_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:bamboo_block", "Wood_Oak_Log"),
            Map.entry("minecraft:bamboo_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:crimson_stem", "Wood_Oak_Log"),
            Map.entry("minecraft:warped_stem", "Wood_Oak_Log"),
            Map.entry("minecraft:crimson_planks", "Wood_Oak_Plank"),
            Map.entry("minecraft:warped_planks", "Wood_Oak_Plank"),

            // Ice
            Map.entry("minecraft:ice", "Rock_Ice"),
            Map.entry("minecraft:packed_ice", "Rock_Ice"),
            Map.entry("minecraft:blue_ice", "Rock_Ice"),
            Map.entry("minecraft:frosted_ice", "Rock_Ice"),

            // Ores
            Map.entry("minecraft:deepslate_coal_ore", "Rock_Slate"),
            Map.entry("minecraft:deepslate_iron_ore", "Rock_Slate"),
            Map.entry("minecraft:deepslate_gold_ore", "Rock_Slate"),
            Map.entry("minecraft:deepslate_copper_ore", "Rock_Slate"),
            Map.entry("minecraft:diamond_ore", "Rock_Crystal_White_Block"),
            Map.entry("minecraft:deepslate_diamond_ore", "Rock_Crystal_White_Block"),
            Map.entry("minecraft:emerald_ore", "Rock_Crystal_White_Block"),
            Map.entry("minecraft:deepslate_emerald_ore", "Rock_Crystal_White_Block"),
            Map.entry("minecraft:lapis_ore", "Rock_Stone_Aqua"),
            Map.entry("minecraft:deepslate_lapis_ore", "Rock_Stone_Aqua"),
            Map.entry("minecraft:deepslate_redstone_ore", "Rock_Slate"),
            Map.entry("minecraft:nether_gold_ore", "Rock_Volcanic"),
            Map.entry("minecraft:nether_quartz_ore", "Rock_Quartzite"),
            Map.entry("minecraft:ancient_debris", "Rock_Volcanic")
    );

    public void connect(String host, int port, String authkey, HytaleLogger LOGGER) throws IOException {
        socket = new Socket(host, port);
        out    = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        in     = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

        out.println(authkey);

        if (isConnected())
            LOGGER.atInfo().log("[HytaleCrossplay] Successfully connected to TCP Server!");

        startListening(LOGGER);
    }

    private void startListening(HytaleLogger LOGGER)
    {
        readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    String[] command = line.split(" ");

                    if (Objects.equals(command[0], "CLPOS"))
                    {
                        // Format: CLPOS USERNAME X Y Z

                        PlayerRef ref = Universe.get().getPlayerByUsername(command[1], NameMatching.EXACT_IGNORE_CASE);
                        if (ref      == null) return;
                        Utilities.Teleport(ref, Double.parseDouble(command[2]), Double.parseDouble(command[3]), Double.parseDouble(command[4]));
                    }
                    else if (Objects.equals(command[0], "BLOCKPLACE"))
                    {
                        // Format: BLOCKPLACE USERNAME X Y Z BLOCK DIMENSION

                         Universe.get().getDefaultWorld().execute(() -> {
                             ChunkStore cs = Universe.get().getDefaultWorld().getChunkStore();
                             Ref<ChunkStore> sRef = cs.getChunkSectionReferenceAtBlock(Integer.parseInt(command[2]), Integer.parseInt(command[3]), Integer.parseInt(command[4]));

                             String block = BLOCK_MAPPING.getOrDefault(command[5], "Rock_Stone");


                             BlockType blockType = BlockType.getAssetMap().getAsset(block);
                             int blockId = BlockType.getAssetMap().getIndex(block);

                             BlockOperations.setBlock(cs, sRef, Integer.parseInt(command[2]), Integer.parseInt(command[3]), Integer.parseInt(command[4]), blockId, blockType, 0, 0, 0);
                         });
                    }
                    else if (Objects.equals(command[0], "JOIN"))
                    {
                        // Format: JOIN USERNAME X Y Z
                        World world = Universe.get().getDefaultWorld();
                        if (world == null) {
                            LOGGER.atWarning().log("[HytaleCrossplay] Ignoring JOIN: default world is not ready.");
                            continue;
                        }

                        String username = command[1];
                        Vector3d position = new Vector3d(
                                Double.parseDouble(command[2]),
                                Double.parseDouble(command[3]),
                                Double.parseDouble(command[4])
                        );
                        world.execute(() -> {
                            Pair<Ref<EntityStore>, INonPlayerCharacter> result = NPCPlugin.get().spawnNPC(
                                    world.getEntityStore().getStore(),
                                    "Minecraft_Player",
                                    null,
                                    position,
                                    new Rotation3f(0, 0, 0)
                            );
                            if (result == null) {
                                LOGGER.atWarning().log("[HytaleCrossplay] Could not spawn Minecraft player " + username + ".");
                                return;
                            }

                            players.put(username, result);
                        });
                    }
                    else if (Objects.equals(command[0], "MOVE"))
                    {
                        // Format: MOVE USERNAME X Y Z YAW PITCH SNEAKING SPRINTING
                        World world = Universe.get().getDefaultWorld();
                        if (world == null) {
                            LOGGER.atWarning().log("[HytaleCrossplay] Ignoring MOVE: default world is not ready.");
                            continue;
                        }
                        String username = command[1];
                        world.execute(() -> {
                            Pair<Ref<EntityStore>, INonPlayerCharacter> player = players.get(username);
                            if (player == null) return;
                            Ref<EntityStore> entityRef = player.first();
                            if (!entityRef.isValid()) {
                                players.remove(username, player);
                                LOGGER.atWarning().log("[HytaleCrossplay] Removed stale Minecraft player reference for " + username + ".");
                                return;
                            }
                            TransformComponent tc = world.getEntityStore().getStore().getComponent(
                                    entityRef,
                                    TransformComponent.getComponentType()
                            );
                            if (tc == null) return;
                            tc.setPosition(new Vector3d(Double.parseDouble(command[2]), Double.parseDouble(command[3]), Double.parseDouble(command[4])));
                            tc.setRotation(new Rotation3f((float) Math.toRadians(Float.parseFloat(command[6])), (float) Math.toRadians(Float.parseFloat(command[5])), 0));
                        });
                    }
                    else if (Objects.equals(command[0], "UPDCHUNK"))
                    {
                        // Format: UPDCHUNK [98048 BLOCKS IN FORMAT: X Y Z BLOCK]
                        World world = Universe.get().getDefaultWorld();
                        if (world == null) {
                            LOGGER.atWarning().log("[HytaleCrossplay] Ignoring UPDCHUNK: default world is not ready.");
                            continue;
                        }

                        int blockCount = (command.length - 1) / 4;
                        AtomicInteger sampledUpdates = new AtomicInteger();
                        AtomicInteger missingSections = new AtomicInteger();
                        AtomicInteger failedUpdates = new AtomicInteger();
                        LOGGER.atInfo().log("[HytaleCrossplay] Received UPDCHUNK with " + blockCount + " block records.");

                        world.execute(() -> {
                            ChunkStore cs = Universe.get().getDefaultWorld().getChunkStore();
                            // couldnt keep up with these stuff and errors, so AI assisted me on this one

                            for (int i = 1; i + 3 < command.length; i += 4) {
                                int x = Integer.parseInt(command[i]);
                                int y = Integer.parseInt(command[i + 1]);
                                int z = Integer.parseInt(command[i + 2]);

                                String block = BLOCK_MAPPING.getOrDefault(command[i + 3], "Rock_Stone");


                                BlockType blockType = BlockType.getAssetMap().getAsset(block);
                                int blockId = BlockType.getAssetMap().getIndex(block);

                                cs.getChunkSectionReferenceAsync(
                                        ChunkUtil.chunkCoordinate(x),
                                        ChunkUtil.chunkCoordinate(y),
                                        ChunkUtil.chunkCoordinate(z),
                                        2 | 4
                                ).thenAcceptAsync(sRef -> {
                                    if (sRef == null || !sRef.isValid()) {
                                        if (missingSections.getAndIncrement() < 3) {
                                            LOGGER.atWarning().log("[HytaleCrossplay] UPDCHUNK lookup returned "
                                                    + (sRef == null ? "null" : "invalid")
                                                    + " for block " + x + " " + y + " " + z
                                                    + " (section coordinates: "
                                                    + ChunkUtil.chunkCoordinate(x) + " "
                                                    + ChunkUtil.chunkCoordinate(y) + " "
                                                    + ChunkUtil.chunkCoordinate(z)
                                                    + ", supported block Y: "
                                                    + ChunkUtil.MIN_Y + "-" + ChunkUtil.HEIGHT_MINUS_1
                                                    + ").");
                                        }
                                        return;
                                    }

                                    boolean changed = BlockOperations.setBlock(
                                            cs, sRef, x, y, z,
                                            blockId, blockType, 0, 0, 0
                                    );
                                    if (sampledUpdates.getAndIncrement() < 3) {
                                        LOGGER.atInfo().log("[HytaleCrossplay] UPDCHUNK setBlock at "
                                                + x + " " + y + " " + z + " returned " + changed + ".");
                                    }
                                }, world).exceptionally(error -> {
                                    if (failedUpdates.getAndIncrement() < 3) {
                                        LOGGER.atWarning().log("[HytaleCrossplay] UPDCHUNK failed at "
                                                + x + " " + y + " " + z + ": " + error);
                                    }
                                    return null;
                                });
                            }
                        });
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        readerThread.start();
    }

    private synchronized void send(String message)
    {
        if (out != null && !socket.isClosed())
            out.println(message);
    }

    public void close() {
        try {
            if (socket != null)
                socket.close();
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public void JoinEvent(String username, double x, double y, double z) {
        send("JOIN " + username + " " + x + " " + y + " " + z);
    }

    public void MoveEvent(String username, double x, double y, double z, float yaw, float pitch, boolean sneak, boolean sprint)
    {
        send("MOVE " + username + " " + x + " " + y + " " + z + " " + yaw + " " + pitch + " " + sneak + " " + sprint);
    }

    public void PlaceBlockEvent(String username, double x, double y, double z, String block, String dimension)
    {
        send("BLOCKPLACE " + username + " " + x + " " + y + " " + z + " " + block + " " + dimension);
    }

    public void ChatEvent(String username, String message)
    {
        send("CHAT " + username + " " + message);
    }
}
