# CLAUDE.md

`OberonEnder` — permission-sized ender chests for the Oberon server. Main class `me.saif.betterenderchests.OberonEnder`,
data folder `plugins/OberonEnder/`. The Java package name `me.saif.betterenderchests` was kept on purpose.

## Build

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f pom.local.xml clean package   # -> target/OberonEnder.jar
```

- `pom.xml` depends on `org.spigotmc:spigot` (BuildTools only, not installed here). `pom.local.xml` (git-ignored via
  `.git/info/exclude`) is `pom.xml` without that dependency; regenerate it after editing `pom.xml`.
- `ShowItem` and `InteractiveChat` are system-scope jars under `~/.m2`; locally they are compile-only stubs.
- Folia API needs JDK 21+ to compile, the code still targets Java 17.

## Contracts

- **Unreadable chests are never saved** (`ItemStackSerializer` throws, `EnderChestSnapshot.loadFailed`). Never turn
  a read failure into an empty chest again; that wiped player chests on the live server.
- **Items are read and written with the server's own codec** (`ItemStack.deserializeBytes` / `serializeAsBytes`, container
  handled by `utils/RawNbt`). The bundled NBT-API is only the fallback: it does not know new Minecraft versions and on
  Paper 26.3 build 151 it failed with `ITEMSTACK_BUKKITMIRROR`, which left every chest unreadable (and locked).
- **Permission nodes stay `enderchest.*`** — the live server's LuckPerms groups use them.
- Config changes go through `data/ConfigUpdater` (`config-version`), so owner values are kept.
- **Ender chest sharing (`share/`, Paper only) never touches the live chest**: a share is a `ShareSnapshot` of marked
  clones (`PreviewItems`), every click/drag/creative event under a `PreviewHolder` is cancelled at LOWEST and again at
  HIGHEST (`PreviewGuard`), and a marked item outside a preview is deleted. Keep all three layers. Previews are closed
  in `onDisable` (an unguarded open preview would hand out clones). Chat tokens are swapped by wrapping
  `AsyncChatEvent#renderer()` at MONITOR, because EssentialsChat flattens `event.message()` to legacy text.
- Unit tests cannot touch `Material#isAir`/`isItem`, `org.bukkit.Sound` or `OberonEnder` (registry/server needed):
  use `PreviewItems.isAir` and keep loggers behind `ShareManager.logger()`.

## Test

`mvn test` covers the share guard (every click type/slot cancelled), share service, chat token replacement and the
v9→v10 config update, plus the SQL safety, the item container (`RawNbt`), sound parsing, the lid counter (`LidTracker`) and the
vanish check. Behaviour on a real server was checked on a local
Paper 26.2 server with a probe plugin that loads every stored chest through the API.
