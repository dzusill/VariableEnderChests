# Ender Chest Sharing

Players show their ender chest to others without giving anything away. Type `:ec:` in chat (or use `/ecshare`) and the
token turns into clickable text. Anyone who clicks it gets a **read-only copy** of the chest.

Needs **Paper** (or a fork). On Spigot the feature turns itself off.

## How players use it

| What | Result |
|---|---|
| `:ec:` in a chat message | the token becomes `[Adam's Ender Chest]`: hover for a summary, click to open |
| `/ecshare` | posts "Adam is sharing their ender chest: [View]" to everybody |
| `/ecshare <player>` | only that player gets the clickable message |
| `/ecshare revoke` | old links stop working |

`:ec:`, `[enderchest]` and `[echest]` work in any upper or lower case. Hovering the text shows the item count and the
most common items. Inside the preview, **right-click a shulker box or bundle** to see what is in it. The **Back** button
returns to the chest, **Close** closes it.

## Why nothing can be taken or duplicated

1. **The preview is a copy.** It is taken when the owner shares and never points at the real chest. Even if something
   went wrong in the preview, the owner's items stay where they are.
2. **Every interaction is cancelled.** While a preview is open, all clicks are cancelled in both inventories. That covers
   shift-click, number keys, offhand swap, Q / Ctrl+Q, double-click collecting, middle click, dragging, creative actions
   and hoppers. If another plugin un-cancels a click, OberonEnder cancels it again and logs a warning.
3. **Copies are marked.** Every item in a preview carries a hidden marker. If a marked item ever shows up outside a
   preview (inventory, cursor, dropped, picked up, placed), it is deleted. The deletion is logged and staff with
   `enderchest.share.alert` get a message.
4. Creative-mode players cannot open previews (`block-creative-viewers`). Open previews close on `/oberonender reload`
   and when the plugin is disabled.

Nothing is ever written back: a preview cannot change stored chests. A chest that could not be read
([Safe Storage](safe-storage.md)) cannot be shared.

## Limits

- Shares live in memory and expire after `expire-seconds` (default 10 minutes). A restart removes them all.
- One player can have `max-active-per-player` shares (default 3). Sharing again drops the oldest.
- `cooldown-seconds` between shares (default 30). `enderchest.share.bypass-cooldown` skips it.
- Only the rows the owner currently has are shown. Items in the [retrieval inventory](retrieval-inventory.md) are not.
- A message that another plugin blocks (chat filter, mute, chat lock) never creates a share.

## Configuration

Everything is in `share:` in [config.yml](../configuration/config.md): switches, times, limits, tokens, GUI materials
and slots, and sounds. Every text and colour is in the lang files (`configurable.share` in `lang/english.yml`), see
[Messages & Language](../configuration/messages.md). Set a message to `''` to turn it off.

Changes apply on `/oberonender reload`. Only `share.command.name` and `share.command.aliases` need a restart.

### Placeholders in the share messages

| Placeholder | Where | Value |
|---|---|---|
| `<player>` | all | owner of the shared chest |
| `<button>` | broadcast, private-sent, private-received | the clickable `button` text |
| `<target>` | private-sent, list-private | the player it was shared with |
| `<viewer>` | owner-notify | who opened the share |
| `<items>` `<stacks>` `<rows>` | hover, gui title, info lore | item count, stacks, rows |
| `<top-items>` | hover (alone on a line) | the most common items, one line each (`hover-item-line`) |
| `<amount>` `<item>` | hover-item-line | amount and item name |
| `<more>` | hover-more | how many more item types |
| `<time>` | cooldown, info lore, list-entry | time left (`time-minutes` / `time-seconds`) |
| `<age>` | info lore | time since it was shared |
| `<count>` | revoked, revoked-other, list-header | number of shares |
| `<id>` `<type>` | list-entry | share id, list-public / list-private |
| `<command>` | usage, broadcast-disabled | the command as typed |

## Chat plugins

The token is replaced in the finished chat line, after the chat plugin has formatted it. Formats from EssentialsChat and
similar plugins stay as they are. The listener runs at `MONITOR`, so a message cancelled by an earlier plugin is ignored.
