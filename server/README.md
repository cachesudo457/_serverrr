# ⠀ (NeoForge 1.21.1)

**Status: untested.** It has not been compiled or played. If the build fails, send Claude the red error text.

## Get the .jar
**Online (nothing to install):** make a GitHub repository, upload everything in this folder
(including the hidden `.github` folder), open the **Actions** tab, wait for the green tick,
download `blank-jar` and unzip it.

**On your PC:** install Java 21 and Gradle 8.10, open this folder in a terminal, run `gradle build`.
The jar appears in `build/libs/`.

Put the jar in your `mods` folder with NeoForge 1.21.1 installed.

## Play
Multiplayer -> the top server, "Minecraft Server". It is really a private world on your own PC.
A full run takes roughly 15 minutes. It only changes its own world.

## The real crash
At the end of stage 4 the game **really crashes** (on purpose). The world is saved first. Open
Minecraft again and rejoin to carry on. To turn it off, set `realCrash=false` in
`config/blank.properties`. If you share the mod, tell people it does this.

## Day 100
Once per world, on day 100 in the overworld, the screen turns black with a message and your world
switches to old textures. They switch back when you sleep through to morning, or on the morning of
day 101. This uses Programmer Art, plus **Golden Days Base** and **Golden Days Alpha** if they are
in your `resourcepacks` folder. Test with `/blank blast`, then sleep or type `/blank back`.

## Testing (type in chat)
- `/blank next` - skip to the next stage
- `/blank stage 6` - jump to a stage (0-8)
- `/blank stop` - calm everything down
- `/blank mind` - trigger the next mind game (stages 1-5)

Start again: delete the `mc_server_25565` world from Singleplayer.

## Stages
0 empty server - 1 footsteps and knocks - 2 someone joins - 3 it learns you - 4 corruption, kick -
5 worse, 1 minute ban - 6 the unrendered place - 7 the waiting room - 8 quiet
