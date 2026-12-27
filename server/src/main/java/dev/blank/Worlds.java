package dev.blank;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Corruption of the overworld, and the two places underneath it. */
public final class Worlds {
    public static final ResourceKey<Level> UNRENDERED = key("unrendered");
    public static final ResourceKey<Level> WAITING = key("waiting_room");

    private static ResourceKey<Level> key(String name) {
        return ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath(Blank.ID, name));
    }

    /** Changes a few surface blocks near, but never right next to, the player. */
    public static void corrupt(ServerLevel level, BlockPos around, int strength) {
        RandomSource r = level.random;
        for (int i = 0; i < strength; i++) {
            int dx = r.nextInt(49) - 24, dz = r.nextInt(49) - 24;
            if (Math.abs(dx) < 4 && Math.abs(dz) < 4) continue;
            BlockPos top = level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    around.offset(dx, 0, dz)).below();
            BlockState state = level.getBlockState(top);
            if (state.isAir() || level.getBlockEntity(top) != null) continue;
            switch (r.nextInt(4)) {
                case 0 -> set(level, top, Blank.STATIC_BLOCK.get().defaultBlockState());
                case 1 -> set(level, top.above(3 + r.nextInt(8)), state);   // a piece floats away
                case 2 -> set(level, top, Blocks.AIR.defaultBlockState());   // a piece is missing
                default -> { for (int h = 1; h < 5; h++) set(level, top.above(h), state); } // stretched
            }
        }
    }

    /** A void holding broken copies of wherever you were standing. */
    public static void buildUnrendered(ServerLevel from, BlockPos home, ServerLevel to) {
        RandomSource r = to.random;
        for (int island = 0; island < 3; island++) {
            int cz = island * 14;
            for (int x = -5; x <= 5; x++)
                for (int y = -3; y <= 5; y++)
                    for (int z = -5; z <= 5; z++) {
                        BlockState s = from.getBlockState(home.offset(x, y, z));
                        if (r.nextInt(100) < island * 18) s = Blocks.AIR.defaultBlockState();
                        else if (!s.isAir() && r.nextInt(100) < island * 12)
                            s = Blank.STATIC_BLOCK.get().defaultBlockState();
                        set(to, new BlockPos(x, 64 + y, cz + z), s);
                    }
        }
        for (int z = 0; z <= 38; z++) {          // a guaranteed path to the door
            set(to, new BlockPos(0, 63, z), Blank.STATIC_BLOCK.get().defaultBlockState());
            set(to, new BlockPos(0, 64, z), Blocks.AIR.defaultBlockState());
            set(to, new BlockPos(0, 65, z), Blocks.AIR.defaultBlockState());
        }
        for (int x = -1; x <= 1; x++)
            for (int y = 64; y <= 67; y++)
                if (x != 0 || y > 65) set(to, new BlockPos(x, y, 38), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        set(to, new BlockPos(0, 66, 37), Blocks.SOUL_LANTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    /** A long yellow corridor with rooms that go nowhere. */
    public static void buildWaitingRoom(ServerLevel level) {
        for (int z = -2; z <= 50; z++)
            for (int x = -7; x <= 7; x++)
                for (int y = 63; y <= 67; y++) {
                    boolean shell = y == 63 || y == 67 || Math.abs(x) == 7 || z == -2 || z == 50;
                    boolean wall = Math.abs(x) == 2 && !(z % 9 == 4 && y < 66);
                    boolean divider = Math.abs(x) > 2 && z % 9 == 0;
                    Block b = Blocks.AIR;
                    if (y == 63) b = Blocks.YELLOW_TERRACOTTA;
                    else if (y == 67) b = (x == 0 && z % 5 == 2) ? Blocks.OCHRE_FROGLIGHT : Blocks.SMOOTH_SANDSTONE;
                    else if (shell || wall || divider) b = Blocks.STRIPPED_BIRCH_WOOD;
                    set(level, new BlockPos(x, y, z), b.defaultBlockState());
                }
        // somebody sleeps here
        set(level, new BlockPos(5, 64, 22), Blocks.RED_BED.defaultBlockState());
        set(level, new BlockPos(5, 64, 21), Blocks.RED_BED.defaultBlockState().setValue(
                net.minecraft.world.level.block.BedBlock.PART,
                net.minecraft.world.level.block.state.properties.BedPart.HEAD));
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
