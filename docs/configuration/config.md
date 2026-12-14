# config.yml

Lives in `plugins/OberonEnder/config.yml`. New keys are added automatically on update; your values are never overwritten.

```yaml
config-version: 10  # managed by the plugin, do not edit
```

## Database

```yaml
database:
  mysql: false
  host: 'localhost'
  port: 3306
  database: 'database'
  username: 'username'
  password: 'password'
```

`mysql: false` stores everything in `plugins/OberonEnder/data.db`. Set it to `true` only with a MySQL database ready. **Needs a restart.**

## Chest size

| Key | Default | Meaning |
|---|---|---|
| `default-rows` | `3` | rows for players without an `enderchest.size.<rows>` node (0–6). `0` = permission required |
| `convert-current-ender-chest` | `true` | copy a player's vanilla ender chest into OberonEnder on join |

## Language

| Key | Default | Meaning |
|---|---|---|
| `default-locale` | `en_us` | locale used when the player's own locale has no lang file |

See [Messages & Language](messages.md).

## Commands and placeholders

```yaml
papi-identifier: 'oberonender'
open-enderchest-commands:
  - 'enderchest'
  - 'echest'
  - 'ec'
```

- `papi-identifier` — placeholders become `%<identifier>_rows%`. See [Placeholders](../placeholders.md).
- `open-enderchest-commands` — the first entry is the command, the rest are aliases.

Both need a **restart**.

## Restrictions

```yaml
disabled-worlds:
  - 'creative'
blacklisted-items:
  - 'COMMAND_BLOCK'
```

- `disabled-worlds` — in these worlds players get the vanilla ender chest, by block and by command.
- `blacklisted-items` — materials that cannot be put in a chest. An invalid name is logged and ignored.

## Sounds

`sounds.block.*` and `sounds.command.*` — see [Sounds](../features/sounds.md).

## Vanish

```yaml
vanish:
  silent-open: true
```

`silent-open: true` — a player in vanish opens the ender chest **block** without moving its lid, so nobody around sees or hears it. The vanished player still hears their own sound from `sounds.block.*`. Set it to `false` to treat vanished players like everyone else. See [Integrations](../integrations.md).

## Ender chest sharing

The `share:` section configures [Ender Chest Sharing](../features/share-preview.md). Every key has a comment in the
shipped config.yml.

| Key | Default | Meaning |
|---|---|---|
| `share.enabled` | `true` | turn the whole feature on or off |
| `share.command.name` / `.aliases` | `ecshare` / `shareec`, `ecs` | command names (**restart**) |
| `share.command.public-broadcast` | `true` | `false`: `/ecshare` alone does not post to chat |
| `share.chat.enabled` | `true` | replace tokens in chat |
| `share.chat.tokens` | `:ec:`, `[enderchest]`, `[echest]` | words that become the clickable chest |
| `share.chat.max-tokens-per-message` | `1` | tokens per message that become clickable |
| `share.cooldown-seconds` | `30` | time between shares (0 = none) |
| `share.expire-seconds` | `600` | how long a share can be opened |
| `share.max-active-per-player` | `3` | shares per player, the oldest is dropped |
| `share.allow-empty` | `false` | allow sharing an empty chest |
| `share.block-creative-viewers` | `true` | creative players cannot open previews |
| `share.close-on-world-change` | `true` | close the preview when the viewer changes world |
| `share.notify-owner-on-view` | `false` | tell the owner who opened their share |
| `share.hover-top-items` | `5` | item types listed in the hover text |
| `share.log-shares` | `true` | log every share to the console |
| `share.nested-preview.shulker-boxes` / `.bundles` | `true` | right-click to look inside |
| `share.nested-preview.max-depth` | `3` | how deep previews can go |
| `share.gui.control-row` | `true` | bottom row with owner head and close button |
| `share.gui.filler` | `BLACK_STAINED_GLASS_PANE` | empty slots of that row (`AIR` = nothing) |
| `share.gui.info-item` / `close-button` / `back-button` | | `material` and `slot` (0–8), `enabled` |
| `share.sounds.share` / `open` / `denied` | | same format as `sounds` above |
