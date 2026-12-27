package dev.blank;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runs the story. Stages:
 * 0 empty server, 1 small wrong things, 2 someone joins, 3 it learns you, 4 corruption then kick,
 * 5 aftermath then ban, 6 unrendered, 7 waiting room, 8 quiet
 */
public final class Director {
    public static final UUID GHOST = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final String[] CHAT_ERRORS = {
        "[Render thread/WARN] Failed to unload player: they are looking back",
        "[Server thread/ERROR] chunk[0, 0] remembers a different shape",
        "[ChunkIO] Saved 1 player. Expected 1. Found 2.",
        "[Sound engine/WARN] Footstep has no owner",
        "[Network] Packet received from inside the house",
        "java.lang.NullPointerException: you.shadow is null",
        "[Auth] Verified username \"\" (again)",
        "[Lighting] Could not light block: something is standing on it",
    };

    private static int ticks, lookBackCooldown, endTimer;
    private static boolean entered, ghostListed, leaving;
    private static float lastYaw;
    private static Tenant tenant;
    private static final List<Tenant> watchers = new ArrayList<>();
    private static final Deque<Vec3> trail = new ArrayDeque<>();
    private static String remembered;
    private static BlockState copied;
    private static BlockPos home;

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (leaving || !haunted(server) || server.getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = p.serverLevel();
        RandomSource r = level.random;
        ticks++;

        if (!entered) {
            entered = true;
            Bridge.send(Bridge.Event.TITLE_WRONG);
            say(p, Component.translatable("multiplayer.player.joined", p.getName()).withStyle(ChatFormatting.YELLOW));
            if (State.stage >= 2 && State.stage < 8) listGhost(p);
            if (State.stage == 6) enterUnrendered(p);
            if (State.stage == 7) enterWaitingRoom(p);
        }

        trail.addLast(p.position());
        if (trail.size() > 120) trail.removeFirst();     // where you were 6 seconds ago

        switch (State.stage) {
            case 0 -> { if (ticks > 1800) advance(); }
            case 1 -> {
                if (ticks % 400 == 200) echoStep(p);
                if (ticks % 700 == 500) knock(p);
                if (ticks > 1800) advance();
            }
            case 2 -> {
                if (ticks == 20) join(p);
                haunt(p);
                if (ticks > 2400) advance();
            }
            case 3 -> {
                haunt(p);
                stare(p);
                if (ticks == 100) header(p, "Players online: 2", "one of them is standing still");
                if (ticks % 600 == 300) watcher(p);
                if (ticks % 500 == 450 && copied != null) buildBehind(p);
                if (ticks == 900) say(p, Component.translatable("multiplayer.player.joined", p.getName())
                        .withStyle(ChatFormatting.YELLOW));      // you join a second time
                if (ticks % 800 == 700 && remembered != null) ghostSay(p, remembered);
                if (ticks > 2400) advance();
            }
            case 4, 5 -> {
                haunt(p);
                stare(p);
                if (ticks % 10 == 0) Worlds.corrupt(level, p.blockPosition(), State.stage == 4 ? 6 : 14);
                if (ticks % 240 == 100) { error(p); Bridge.send(Bridge.Event.GLITCH); }
                if (ticks % 400 == 200) watcher(p);
                if (ticks > 2000) {
                    boolean ban = State.stage == 5;
                    State.stage++;
                    if (ban) State.banUntil = System.currentTimeMillis() + 60_000;
                    State.save();
                    reset();
                    leaving = true;
                    Bridge.send(ban ? Bridge.Event.BAN : Bridge.Event.KICK);
                }
            }
            case 6 -> {
                if (level.dimension() != Worlds.UNRENDERED) { if (ticks > 60) enterUnrendered(p); break; }
                if (p.getY() < 45) p.teleportTo(level, 0.5, 64, 0.5, 0, 0);
                if (ticks % 200 == 100) sound(p, Blank.HUM.get(), p.position(), 0.8f, 0.7f);
                if (ticks % 300 == 250) error(p);
                if (p.getZ() > 36 && Math.abs(p.getX()) < 2) { advance(); enterWaitingRoom(p); }
            }
            case 7 -> waitingRoom(p);
            default -> {
                if (ticks == 200) say(p, Component.literal("Server closed for maintenance. Nothing was wrong.")
                        .withStyle(ChatFormatting.GRAY));
                if (ticks == 600) header(p, "Players online: 1", "you");
                if (ticks == 1600) ghostSay(p, "thank you for the room");
            }
        }
    }

    private static boolean haunted(MinecraftServer server) {
        return server.getWorldData().getLevelName().equals(State.WORLD);
    }

    private static void advance() {
        State.stage = Math.min(8, State.stage + 1);
        State.save();
        ticks = 0;
    }

    // ---- psychological tricks ----

    private static void haunt(ServerPlayer p) {
        RandomSource r = p.getRandom();
        if (ticks % 140 == 70) echoStep(p);
        if (ticks % 900 == 800) knock(p);
        if (ticks % 800 == 400) sound(p, Blank.BREATH.get(), behind(p, 3), 0.7f, 1);
        if (lookBackCooldown > 0) lookBackCooldown--;
        float turned = Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() - lastYaw));
        if (ticks % 8 == 0) {
            if (turned > 140 && lookBackCooldown == 0) {          // you spun round to check
                ghostSay(p, r.nextBoolean() ? "you checked" : "not that way");
                lookBackCooldown = 1200;
            }
            lastYaw = p.getYRot();
        }
        // It waits at the edge of your view. The client hides it if you look straight at it.
        if (tenant == null || tenant.isRemoved() || tenant.level() != p.level()) tenant = spawn(p, 0);
        if (tenant != null && (ticks % 200 == 0 || tenant.distanceTo(p) < 4)) {
            double side = r.nextBoolean() ? 50 : -50;
            Vec3 spot = ground(p.serverLevel(), around(p, side, 10 + r.nextInt(8)));
            tenant.moveTo(spot.x, spot.y, spot.z, 0, 0);
        }
        if (tenant != null) tenant.face(p.position());
    }

    private static void echoStep(ServerPlayer p) {
        Vec3 past = trail.peekFirst();
        if (past == null) return;
        if (past.distanceToSqr(p.position()) < 4) past = behind(p, 5);
        sound(p, SoundEvents.GRASS_STEP, past, 1.2f, 0.8f);
    }

    private static void knock(ServerPlayer p) {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-10, -3, -10), c.offset(10, 3, 10))) {
            BlockState s = p.level().getBlockState(pos);
            if (s.getBlock() instanceof DoorBlock door) {
                door.setOpen(null, p.level(), s, pos, !door.isOpen(s));
                sound(p, Blank.KNOCK.get(), Vec3.atCenterOf(pos), 1, 1);
                return;
            }
        }
        sound(p, Blank.KNOCK.get(), behind(p, 6), 1, 1);
    }

    private static void stare(ServerPlayer p) {
        for (Animal a : p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(24))) {
            a.getNavigation().stop();
            a.getLookControl().setLookAt(p, 90, 90);
        }
    }

    private static void buildBehind(ServerPlayer p) {
        BlockPos pos = BlockPos.containing(ground(p.serverLevel(), behind(p, 9)));
        if (p.level().getBlockState(pos).isAir() && copied.canSurvive(p.level(), pos)) {
            p.level().setBlock(pos, copied, Block.UPDATE_ALL);
            sound(p, copied.getSoundType().getPlaceSound(), Vec3.atCenterOf(pos), 1, 1);
        }
    }

    private static void watcher(ServerPlayer p) {
        watchers.removeIf(w -> {
            boolean gone = w.isRemoved() || w.level() != p.level() || w.distanceTo(p) < 14 || w.tickCount > 600;
            if (gone) w.discard();
            return gone;
        });
        if (watchers.size() >= 4) return;
        Tenant w = spawn(p, 1);
        if (w == null) return;
        Vec3 spot = ground(p.serverLevel(), around(p, p.getRandom().nextInt(360), 28));
        w.moveTo(spot.x, spot.y, spot.z, 0, 0);
        w.face(p.position());
        watchers.add(w);
    }

    // ---- the fake player ----

    private static FakePlayer ghost(ServerPlayer p) {
        return FakePlayerFactory.get(p.serverLevel(), new GameProfile(GHOST, "_"));
    }

    private static void listGhost(ServerPlayer p) {
        ghostListed = true;
        p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(ghost(p))));
    }

    private static void join(ServerPlayer p) {
        listGhost(p);
        say(p, Component.translatable("multiplayer.player.joined", Component.literal(""))
                .withStyle(ChatFormatting.YELLOW));
        sound(p, Blank.STATIC.get(), p.position(), 0.4f, 1);
    }

    private static void header(ServerPlayer p, String top, String bottom) {
        p.connection.send(new ClientboundTabListPacket(Component.literal(top), Component.literal(bottom)));
    }

    // ---- ending ----

    private static void enterUnrendered(ServerPlayer p) {
        ServerLevel to = p.server.getLevel(Worlds.UNRENDERED);
        if (to == null) return;
        ServerLevel over = p.server.overworld();
        home = p.level() == over ? p.blockPosition() : over.getSharedSpawnPos();
        Worlds.buildUnrendered(over, home, to);
        p.teleportTo(to, 0.5, 64, 0.5, 0, 0);
        Bridge.send(Bridge.Event.GLITCH);
        error(p);
    }

    private static void enterWaitingRoom(ServerPlayer p) {
        ServerLevel to = p.server.getLevel(Worlds.WAITING);
        if (to == null) return;
        Worlds.buildWaitingRoom(to);
        p.teleportTo(to, 0.5, 64, 0.5, 0, 0);
        clearEntities();
        ticks = 0;
        endTimer = 0;
    }

    private static void waitingRoom(ServerPlayer p) {
        if (p.level().dimension() != Worlds.WAITING) { if (ticks > 60) enterWaitingRoom(p); return; }
        if (ticks % 160 == 1) sound(p, Blank.HUM.get(), p.position(), 1, 1);
        if (tenant == null || tenant.isRemoved()) {
            if (ticks < 40) return;
            tenant = spawn(p, 0);
            if (tenant == null) return;
            tenant.reveal();
            tenant.moveTo(0.5, 64, 44.5, 0, 0);       // its back is to you
            tenant.turn(0);
        }
        if (endTimer > 0) {
            tenant.face(p.position());
            if (++endTimer == 70) {
                State.stage = 8;
                State.save();
                unlistGhost(p);
                reset();
                ServerLevel over = p.server.overworld();
                Vec3 back = Vec3.atBottomCenterOf(home != null ? home : over.getSharedSpawnPos());
                p.teleportTo(over, back.x, back.y, back.z, 0, 0);
                entered = true;
            }
            return;
        }
        if (ticks % 120 == 80) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
        if (ticks % 120 == 105 && tenant.getZ() - p.getZ() > 8) {       // moves only in the dark
            tenant.moveTo(0.5, 64, tenant.getZ() - 7, 0, 0);
            tenant.turn(0);
            sound(p, SoundEvents.WOOL_STEP, tenant.position(), 2, 0.6f);
        }
        if (tenant.distanceTo(p) < 8) {                                  // it faces you
            endTimer = 1;
            tenant.face(p.position());
            sound(p, Blank.STATIC.get(), tenant.position(), 1, 0.8f);
            Bridge.send(Bridge.Event.FACE);
            ghostSay(p, "there you are " + p.getGameProfile().getName());
        }
    }

    // ---- events, commands, helpers ----

    @SubscribeEvent
    static void chat(ServerChatEvent event) {
        if (haunted(event.getPlayer().server)) remembered = event.getRawText();
    }

    @SubscribeEvent
    static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && haunted(p.server)) copied = event.getPlacedBlock();
    }

    @SubscribeEvent
    static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blank")
                .then(Commands.literal("next").executes(c -> jump(c.getSource().getPlayerOrException(), State.stage + 1)))
                .then(Commands.literal("stage").then(Commands.argument("n", IntegerArgumentType.integer(0, 8))
                        .executes(c -> jump(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n")))))
                .then(Commands.literal("stop").executes(c -> jump(c.getSource().getPlayerOrException(), 8))));
    }

    private static int jump(ServerPlayer p, int stage) {
        if (!haunted(p.server)) return 0;
        State.stage = Math.min(8, stage);
        State.banUntil = 0;
        State.save();
        unlistGhost(p);
        reset();
        if (State.stage != 6 && State.stage != 7 && p.level() != p.server.overworld()) {
            ServerLevel over = p.server.overworld();
            Vec3 s = Vec3.atBottomCenterOf(over.getSharedSpawnPos());
            p.teleportTo(over, s.x, s.y, s.z, 0, 0);
        }
        p.sendSystemMessage(Component.literal("[test] stage " + State.stage));
        return 1;
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        reset();
        leaving = false;
        remembered = null;
        copied = null;
        home = null;
    }

    private static void reset() {
        ticks = 0;
        endTimer = 0;
        entered = false;
        ghostListed = false;
        trail.clear();
        clearEntities();
    }

    private static void clearEntities() {
        if (tenant != null) tenant.discard();
        tenant = null;
        watchers.forEach(Tenant::discard);
        watchers.clear();
    }

    private static void unlistGhost(ServerPlayer p) {
        if (ghostListed) p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(GHOST)));
        ghostListed = false;
        header(p, "", "");
    }

    private static Tenant spawn(ServerPlayer p, int kind) {
        Tenant t = Blank.TENANT.get().create(p.serverLevel());
        if (t == null) return null;
        t.kind(kind);
        Vec3 at = behind(p, 14);
        t.moveTo(at.x, at.y, at.z, 0, 0);
        p.serverLevel().addFreshEntity(t);
        return t;
    }

    private static Vec3 around(ServerPlayer p, double degreesFromView, double distance) {
        double a = Math.toRadians(p.getYRot() + degreesFromView);
        return p.position().add(-Math.sin(a) * distance, 0, Math.cos(a) * distance);
    }

    private static Vec3 behind(ServerPlayer p, double distance) { return around(p, 180, distance); }

    private static Vec3 ground(ServerLevel level, Vec3 v) {
        BlockPos pos = BlockPos.containing(v);
        // underground, stay at the player's height instead of jumping to the surface
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        return Math.abs(top.getY() - v.y) < 12 ? new Vec3(v.x, top.getY(), v.z) : v;
    }

    private static void sound(ServerPlayer p, SoundEvent s, Vec3 at, float volume, float pitch) {
        p.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.AMBIENT, volume, pitch);
    }

    private static void say(ServerPlayer p, Component c) { p.sendSystemMessage(c); }

    private static void ghostSay(ServerPlayer p, String text) {
        say(p, Component.literal("<").append(Component.literal("nobody").withStyle(ChatFormatting.OBFUSCATED))
                .append("> " + text));
    }

    private static void error(ServerPlayer p) {
        say(p, Component.literal(CHAT_ERRORS[p.getRandom().nextInt(CHAT_ERRORS.length)])
                .withStyle(ChatFormatting.RED));
    }
}
