package dev.blank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.commands.Commands;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Everything here is about you. It only uses what you do inside this world. */
public final class Mind {
    private static final List<Integer> deck = new ArrayList<>();
    private static int ticks, still, sky, broken, placed;
    private static Vec3 lastPos = Vec3.ZERO;
    private static BlockPos firstSpot;
    private static boolean greeted;

    private static boolean active(ServerPlayer p) {
        return p.server.getWorldData().getLevelName().equals(State.WORLD) && State.stage >= 1 && State.stage <= 5;
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        var players = event.getServer().getPlayerList().getPlayers();
        if (players.isEmpty() || !active(players.get(0))) return;
        ServerPlayer p = players.get(0);
        ticks++;
        if (firstSpot == null) firstSpot = p.blockPosition();

        if (!greeted && ticks > 100) {          // it noticed how long you were away
            greeted = true;
            if (State.lastSeen > 0) {
                long minutes = Math.max(1, (System.currentTimeMillis() - State.lastSeen) / 60_000);
                chat(p, "you were gone " + minutes + (minutes == 1 ? " minute" : " minutes") + ". we waited.");
            }
        }
        if (ticks % 200 == 0) {
            State.lastSeen = System.currentTimeMillis();
            State.save();
        }

        still = p.position().distanceToSqr(lastPos) < 0.001 ? still + 1 : 0;
        lastPos = p.position();
        if (still == 400) chat(p, "you can move. i'm not behind you.");
        sky = p.getXRot() < -70 ? sky + 1 : 0;
        if (sky == 100) chat(p, "there's nothing up there. look down.");

        if (ticks % 900 == 0) trick(p);        // one new thing every 45 seconds
    }

    /** Deals tricks like cards, so none repeats until all have happened. */
    private static void trick(ServerPlayer p) {
        if (deck.isEmpty()) {
            for (int i = 0; i < 9; i++) deck.add(i);
            Collections.shuffle(deck);
        }
        switch (deck.remove(0)) {
            case 0 -> sign(p, "you were", "standing here", "just now", "");
            case 1 -> diary(p);
            case 2 -> torch(p);
            case 3 -> rename(p);
            case 4 -> Bridge.send(Bridge.Event.TOAST);
            case 5 -> Bridge.send(Bridge.Event.SLOT);
            case 6 -> Bridge.send(Bridge.Event.SILENCE);
            case 7 -> chat(p, "you started at " + firstSpot.getX() + " " + firstSpot.getZ()
                    + ". it's still warm there.");
            default -> sign(p, "you broke", broken + " blocks.", "did it hurt", "them?");
        }
    }

    private static void chat(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("<" + p.getGameProfile().getName() + "> " + text));   // in your name
    }

    /** A free, supported spot a few blocks behind the player, or null. */
    private static BlockPos behind(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        BlockPos base = BlockPos.containing(p.position().subtract(flat.scale(5)));
        for (int dy = 3; dy >= -3; dy--) {
            BlockPos pos = base.above(dy);
            if (p.level().getBlockState(pos).isAir() && p.level().getBlockState(pos.below()).isSolid()) return pos;
        }
        return null;
    }

    private static void sign(ServerPlayer p, String... lines) {
        BlockPos pos = behind(p);
        if (pos == null) return;
        p.serverLevel().setBlockAndUpdate(pos, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION,
                        net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(p.getYRot() + 180)));
        if (p.level().getBlockEntity(pos) instanceof SignBlockEntity sign) {
            sign.updateText(text -> {
                for (int i = 0; i < 4; i++) text = text.setMessage(i, Component.literal(lines[i]));
                return text;
            }, true);
        }
    }

    /** A chest holding your diary. You did not write it. */
    private static void diary(ServerPlayer p) {
        BlockPos pos = behind(p);
        if (pos == null) return;
        String name = p.getGameProfile().getName();
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("my diary"), name, 0, List.of(
                page("Today I broke " + broken + " blocks and placed " + placed + "."),
                page("I kept looking behind me. I don't know why."),
                page("I am at " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
                        + " reading this."),
                page("I haven't written the next page yet.\n\nI will.")), true));
        p.serverLevel().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        if (p.level().getBlockEntity(pos) instanceof ChestBlockEntity chest) chest.setItem(13, book);
    }

    private static Filterable<Component> page(String text) {
        return Filterable.passThrough(Component.literal(text));
    }

    /** Puts out one torch that you are not looking at. */
    private static void torch(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-12, -4, -12), c.offset(12, 4, 12))) {
            var block = level.getBlockState(pos).getBlock();
            if (!(block instanceof TorchBlock || block instanceof WallTorchBlock)) continue;
            Vec3 to = Vec3.atCenterOf(pos).subtract(p.getEyePosition()).normalize();
            if (p.getLookAngle().dot(to) > 0.2) continue;
            level.destroyBlock(pos, false);
            return;
        }
    }

    private static void rename(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!held.isEmpty()) held.set(DataComponents.CUSTOM_NAME, Component.literal("not yours"));
    }

    @SubscribeEvent
    static void woke(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && active(p))
            sign(p, "you talk", "in your sleep.", "we answered.", "");
    }

    @SubscribeEvent
    static void broke(BlockEvent.BreakEvent event) { broken++; }

    @SubscribeEvent
    static void place(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer) placed++;
    }

    @SubscribeEvent
    static void commands(RegisterCommandsEvent event) {     // for testing: /blank mind
        event.getDispatcher().register(Commands.literal("blank").then(Commands.literal("mind").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!active(p)) return 0;
            if (firstSpot == null) firstSpot = p.blockPosition();
            trick(p);
            return 1;
        })));
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        ticks = still = sky = broken = placed = 0;
        lastPos = Vec3.ZERO;
        firstSpot = null;
        greeted = false;
        deck.clear();
    }
}
