package dev.blank;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.ChatFormatting;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** On day 100 your own world goes back to how the game used to look. */
public final class OldWorld {
    private static int ticks;
    private static boolean resumed;

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!server.getWorldData().getLevelName().equals(State.WORLD)) return;
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerPlayer p = players.get(0);
        long day = server.overworld().getDayTime() / 24000;

        if (State.oldOn) {
            if (!resumed && ++ticks > 100) {              // you left while it was still the past
                resumed = true;
                Bridge.send(Bridge.Event.OLD_RESUME);
            }
            if (day > State.blastDay) restore(p);          // the next morning
            return;
        }
        boolean allowed = State.stage < 6 || State.stage == 8;   // the ending has its own places
        if (!State.saidBlast && allowed && p.level().dimension() == Level.OVERWORLD && day >= 100) blast(p);
    }

    /** Sleeping through to morning also brings you back. */
    @SubscribeEvent
    static void woke(PlayerWakeUpEvent event) {
        if (State.oldOn && event.getEntity() instanceof ServerPlayer p
                && p.server.getWorldData().getLevelName().equals(State.WORLD)
                && p.level().getDayTime() % 24000 < 1000) restore(p);
    }

    private static void blast(ServerPlayer p) {
        State.saidBlast = true;
        State.oldOn = true;
        State.blastDay = p.server.overworld().getDayTime() / 24000;
        State.save();
        resumed = true;
        hide(p);
        says(p, "how @bout a bl*77s from the p@sT");
        Bridge.send(Bridge.Event.OLD_ON);
    }

    private static void restore(ServerPlayer p) {
        State.oldOn = false;
        State.save();
        hide(p);
        says(p, "back to the pr3sent. did u m!ss it?");
        Bridge.send(Bridge.Event.OLD_OFF);
    }

    /** Nothing can hurt you while you can't see. */
    private static void hide(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 4, false, false));
    }

    private static void says(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("<")
                .append(Component.literal("nobody").withStyle(ChatFormatting.OBFUSCATED))
                .append("> " + text));
    }

    @SubscribeEvent
    static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blank")
                .then(Commands.literal("blast").executes(c -> {       // for testing
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!p.server.getWorldData().getLevelName().equals(State.WORLD)) return 0;
                    blast(p);
                    return 1;
                }))
                .then(Commands.literal("back").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!State.oldOn) return 0;
                    restore(p);
                    return 1;
                })));
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        ticks = 0;
        resumed = false;
    }
}
