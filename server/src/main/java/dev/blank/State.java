package dev.blank;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.neoforged.fml.loading.FMLPaths;

/** Progress is kept in config/blank.properties so a kick or ban survives leaving the world. */
public final class State {
    public static final String WORLD = "mc_server_25565";
    public static int stage;
    public static long banUntil;
    public static long lastSeen;
    public static boolean saidBlast;
    public static boolean oldOn;
    public static long blastDay;
    /** Set realCrash=false in the config file to get a fake kick screen instead. */
    public static boolean realCrash = true;

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("blank.properties"); }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            stage = Integer.parseInt(p.getProperty("stage", "0"));
            banUntil = Long.parseLong(p.getProperty("banUntil", "0"));
            lastSeen = Long.parseLong(p.getProperty("lastSeen", "0"));
            saidBlast = Boolean.parseBoolean(p.getProperty("saidBlast", "false"));
            oldOn = Boolean.parseBoolean(p.getProperty("oldOn", "false"));
            blastDay = Long.parseLong(p.getProperty("blastDay", "0"));
            realCrash = Boolean.parseBoolean(p.getProperty("realCrash", "true"));
        } catch (IOException | NumberFormatException e) {
            stage = 0;
            banUntil = 0;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("stage", Integer.toString(stage));
        p.setProperty("banUntil", Long.toString(banUntil));
        p.setProperty("lastSeen", Long.toString(lastSeen));
        p.setProperty("saidBlast", Boolean.toString(saidBlast));
        p.setProperty("oldOn", Boolean.toString(oldOn));
        p.setProperty("blastDay", Long.toString(blastDay));
        p.setProperty("realCrash", Boolean.toString(realCrash));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Blank");
        } catch (IOException ignored) {
        }
    }

    public static long banSecondsLeft() {
        return Math.max(0, (banUntil - System.currentTimeMillis() + 999) / 1000);
    }
}
