# Commands & Permissions

## Commands

| Command | Aliases | Permission | What it does |
|---|---|---|---|
| `/enderchest` | `/echest`, `/ec` | `enderchest.command` | open your own chest |
| `/enderchest <player>` | | `enderchest.command.others` | open another player's chest (also offline) |
| `/retrieveender [player]` | | `enderchest.retrieve` · `.others` | open the [retrieval inventory](features/retrieval-inventory.md) |
| `/clearenderchest <player>` | `/clearechest` | `enderchest.clear` | clear a chest; run again within the confirm window to confirm |
| `/oberonender reload` | | `enderchest.reload` | [reload](configuration/reloading.md) config and lang files |
| `/enderchestconvert <converter>` | `/echestconvert` | console only | [import](features/converters.md) data |
| `/vecdebug` | | `enderchest.debug` | debug output for admins |
| `/ecshare` | `/shareec`, `/ecs` | `enderchest.share` | post a clickable read-only preview of your chest to chat ([sharing](features/share-preview.md)) |
| `/ecshare <player>` | | `enderchest.share.private` | share it with one player |
| `/ecshare revoke` | | `enderchest.share` | remove your active shares |
| `/ecshare list` | | `enderchest.share.admin` | all active shares |
| `/ecshare revoke <player>` | | `enderchest.share.admin` | remove the shares of a player |
| `/ecshare view <id>` | | `enderchest.share.view` | open a share (what the clickable text runs) |

The names in the first row (`enderchest`, `echest`, `ec`) come from `open-enderchest-commands` in [config.yml](configuration/config.md).
`/ecshare` and its aliases come from `share.command` in the same file.

### From the console

```
/enderchest <player> [other player]
/retrieveender <player> [other player]
```

Opens the chest of *other player* (default: *player*) for the online *player*.

## Permissions

| Permission | Default | Allows |
|---|---|---|
| `enderchest.use` | **true** | open an ender chest block |
| `enderchest.command` | op | `/enderchest` |
| `enderchest.command.others` | op | `/enderchest <player>` |
| `enderchest.modify.others` | op | take and put items in another player's chest (needs `.command.others`) |
| `enderchest.retrieve` | op | `/retrieveender` |
| `enderchest.retrieve.others` | op | `/retrieveender <player>` |
| `enderchest.clear` | op | `/clearenderchest` |
| `enderchest.reload` | op | `/oberonender reload` |
| `enderchest.debug` | op | `/vecdebug` |
| `enderchest.size.1` … `enderchest.size.6` | op | chest of 1–6 rows, highest wins |
| `enderchest.share` | **true** | share a preview (`[ec]` in chat, `/ecshare`) |
| `enderchest.share.view` | **true** | open previews others shared |
| `enderchest.share.private` | **true** | `/ecshare <player>` |
| `enderchest.share.bypass-cooldown` | op | share without the cooldown |
| `enderchest.share.admin` | op | `/ecshare list`, `/ecshare revoke <player>`, open private shares of others |
| `enderchest.share.alert` | op | message when a copied preview item is found and removed |

The node names are unchanged from VariableEnderChests, so existing LuckPerms groups keep working.
