package dev.blank;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** The mod only runs on the built-in server, so server and client share memory. No packets needed. */
public final class Bridge {
    public enum Event { GLITCH, FACE, KICK, BAN, TITLE_WRONG, TOAST, SLOT, SILENCE, OLD_ON, OLD_OFF, OLD_RESUME }
    public static final Queue<Event> EVENTS = new ConcurrentLinkedQueue<>();
    public static void send(Event e) { EVENTS.add(e); }
}
