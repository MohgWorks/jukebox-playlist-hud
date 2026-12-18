# Store page text (same on Modrinth and CurseForge)

**Title:** Jukebox Playlist HUD

**Summary:** See what your Deep Freeze jukebox playlist is playing and what's next, then skip or shuffle with one key.

**Categories:** Modrinth: Utility. CurseForge: Utility & QoL.

**Loaders:** Fabric, Quilt (through Fabric), NeoForge
**Versions:** 26.4, 26.4.1
**Environment (Modrinth):** Client required, server optional.
**Dependencies:** Fabric API (required on Fabric). Nothing on NeoForge.

---

## Description

Minecraft 26.4 lets a jukebox play every disc in a chest on top of it. Nice, but you can't tell what's playing or what's next without opening the chest. **Jukebox Playlist HUD** puts that on your screen.

*(screenshot here: the panel in the corner next to a jukebox with a chest on top)*

### What it does

- **Now playing:** song name, its disc and a progress bar with the time.
- **Up next:** the next songs in the real play order, and how many more are queued.
- **Skip** (`]`): jump to the next disc right away.
- **Shuffle** (`[`): mix up the discs waiting in the chest. Vanilla keeps playing them in the new order, so it still works after you uninstall.
- The panel follows the nearest jukebox that is playing and hides when the music stops.

Keys can be changed in Controls. Corner, offset and how many songs to list are in `config/jukeboxhud.properties`.

### Client or server?

Install it on the client. On any server it shows the song playing now. Up next, skip and shuffle also need the mod on the server (single player always has it). Players and servers without the mod can still connect to each other.

Skip and shuffle follow spawn protection and adventure mode, so nobody can mess with your build's music from outside.

### Requirements

- Minecraft 26.4 or 26.4.1
- Fabric Loader + Fabric API, or NeoForge

### FAQ

**Does it change how jukeboxes work?** No. Skip does the same swap vanilla does when a song ends, and shuffle only reorders the chest.

**Does it need Jade?** No. If you use Jade, try our other mod, Deep Freeze Info.

**Can I use it in my modpack?** Yes.

### License and source

MIT. Made by MohgWorks.
