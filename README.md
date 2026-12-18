# Jukebox Playlist HUD

A small Minecraft 26.4 (Deep Freeze) mod by MohgWorks. In 26.4 a chest on top of a jukebox turns it into a playlist. This mod puts a panel on screen that shows:

- **Now playing:** the song, its disc, and a progress bar with time played / song length.
- **Up next:** the next songs in the order the jukebox will play them, plus how many more are waiting.
- **Key hints** for the two controls below.

And it adds two keys (change them in Options > Controls > Key Binds > Jukebox Playlist HUD):

| Key | Default | What it does |
|---|---|---|
| Skip song | `]` | Starts the next disc in the chest right away. |
| Shuffle playlist | `[` | Puts the discs waiting in the chest in a random order. The HUD's "Up next" list updates. |
| Show/hide jukebox HUD | not bound | Turns the panel on or off. |

The panel follows the nearest playing jukebox within 48 blocks, and disappears when nothing is playing.

## Client and server

- **Client:** required for the HUD.
- **Server:** optional. Without it the HUD still shows the song playing now (for any jukebox). "Up next", skip and shuffle need the mod on the server too, because the chest's contents only exist there. Single player counts as having it.
- Players without the mod can join a server that has it, and the other way round.

Skip and shuffle respect spawn protection and adventure mode: if you can't build there, you can't change the jukebox.

## Config

`config/jukeboxhud.properties` (made on first launch):

```
enabled=true
corner=top_left          # top_left, top_right, bottom_left, bottom_right
offset_x=4
offset_y=4
up_next_lines=3          # 0 to 5
show_key_hints=true
```

## Build

Each loader is its own Gradle build. Both read the shared code in `common/`.

```
cd fabric && ./gradlew build      # fabric/build/libs/jukeboxplaylisthud-<version>-fabric.jar
cd neoforge && ./gradlew build    # neoforge/build/libs/jukeboxplaylisthud-<version>-neoforge.jar
```

Needs JDK 25. Targets Minecraft 26.4 and 26.4.1, Fabric Loader 0.19.5+ with Fabric API, and NeoForge 26.4.

## License

MIT
