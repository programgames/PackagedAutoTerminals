# Holder mode

Holder mode edits a Package Recipe Holder that you carry. It needs no ME network, no link and no
power.

Some machines run on their own, outside any ME network. The terminal does not see them. Before
this mode, you changed their recipes at a Package Recipe Encoder block. Now you take the holder
out of the machine, and you edit it where you stand.

## Open holder mode

- Sneak and right click with the Wireless PackagedAuto Terminal. The terminal needs no link and no
  range for this mode, and it draws no power.
- Or left click the Encoder icon in the tool strip of the wired or the wireless terminal.

The server can turn this mode off with `portableEncoder`. The screen then says "Editing recipe
holders by hand is turned off on this server".

## The two slots

The editor shows two slots in place of the group: Holder and Twin.

| Slot | Use |
|---|---|
| Holder | The holder that you edit. Its recipes appear in the tab row as soon as it lands. |
| Twin | Optional. The holder of the other machine of the pair, for example the Unpackager. |

Each slot takes one holder only.

## Edit a holder

1. Take the holder out of the machine.
2. Open holder mode, then put the holder in the Holder slot.
3. Put the holder of the paired machine in the Twin slot, if you want both lists to stay equal.
4. Edit the recipes as in the normal editor. Save and Delete write to both holders at once.
5. Close the screen. The holders go back to your inventory. If your inventory is full, they drop
   at your feet.
6. Put each holder back into its machine.

If a save would put more than twenty recipes in a holder, the editor refuses, and neither holder
changes.

## Sync

When the two holders differ, the screen says "The two holders differ: press Sync". Sync copies
every missing recipe into the holder that lacks it. It deletes nothing. A blank holder in the Twin
slot becomes a copy of the main holder.

## Scale

The `×N` button works in holder mode too. It scales the recipes of both holders. Read
[The editor](The-editor) for the rules.
