# Getting started

## 1. Craft the terminal

Craft the PackagedAuto Terminal from one ME Terminal and one Package Recipe Holder.

## 2. Place the terminal

The terminal is an AE2 part. A part is a thin block that you attach to a face of an ME cable.

1. Aim at a face of an ME cable.
2. Right click to place the terminal.
3. Power the network. Without power, the part goes dark and the terminal shows no machine.

## 3. Open the terminal

Right click the part. The screen lists every Packager, every Unpackager and every Packaging
Provider of the network. The terminal opens only for a player who holds the Build permission of
the AE2 security on that network.

The terminal joins the machines that work together into a group. A group is normally one Packager
with one Unpackager. Four rules build the groups:

- Machines that carry exactly the same recipes join one group. One shared recipe is not enough.
- Machines that carry the same group name join one group, whatever their recipes.
- A single empty machine joins the group that waits for its role.
- A new Packager and a new Unpackager, both with empty holders, join one group.

The name is the only link that you set yourself. Read [Troubleshooting](Troubleshooting) for the
case of a group that splits in two.

## 4. Write a recipe

1. Left click a group row. The editor opens on a new recipe.
2. Choose the recipe type with the arrows next to its name.
3. Fill the grid. Take an item in hand, then left click a cell.
4. Press Save.

You can also drag an item out of JEI onto a cell, instead of step 3.

The recipe reaches the Packager and the Unpackager in the same gesture. PackagedAuto needs the
same recipe on both sides. If you write one side only, the automation breaks without a message.

To edit a recipe that already exists, unfold its group with the chevron, then right click the
recipe row.

## The gestures of the list

| Gesture | Effect |
|---|---|
| Left click a group row | Open the editor on a new recipe |
| Left click the chevron of a group row | Fold or unfold the recipes of the group |
| Left click the button of a group row | Take blank recipe holders from the network, or copy the recipes that one side lacks to the other side |
| Shift + left click a group row, twice | Send the recipe holders of the group back to the network |
| Right click a recipe row, or left click its pencil | Edit that recipe |
| Left click the cross of a recipe row, twice | Remove that recipe from the group |
| Shift + right click a recipe row, twice | Remove that recipe from the group |
| Left click the pin of a group row | Mark the machines of the group in the world |

The button of a group row shows only when the group needs it. An arrow that enters a box means
that a machine holds no recipe holder. Two turning arrows mean that a recipe sits on one side
only. The button only adds: it never removes a holder or a recipe.

A removal asks for two clicks on the same row, within three seconds. The first click only shows
a warning.

## Search, sort and filter

The search field sits at the top of the screen. Hover it to read its syntax.

| Input | Keeps |
|---|---|
| Free text | The rows whose names contain the text |
| `@mod` | The recipes whose outputs come from that mod, for example `@thermal` |
| `#type` | The recipes of that type, for example `#processing` |

You can combine them. A row must then match every part. The Machines tab takes free text only.

Two buttons sit at the right of the tab strip. The first one cycles the sort order: by name, by
machine, or by recipe count. The second one keeps only the rows that need you, such as a red chip.

## The wireless terminal

Craft the Wireless PackagedAuto Terminal from one PackagedAuto Terminal and one AE2 Wireless
Terminal.

1. Link the wireless terminal in an ME Security Terminal.
2. Right click with it anywhere in range. It works from either hand.

The wireless terminal draws power from its own buffer, like every other wireless terminal of AE2.
Out of range or out of power, the screen closes. The terminal does not show a network that it no
longer reaches.

The screen also closes when the terminal leaves its slot. The tooltip of the item says Linked or
Unlinked.

### The opening key

Open Controls, then the PackagedAuto Terminals category, and bind "Open the wireless terminal".
The key has no default. It opens the wireless terminal from your inventory, without the item in
hand.

### AE2WUT

With AE2WUT installed, the terminal becomes a mode of the Wireless Universal Terminal. The
opening key works even when the universal terminal sits on another mode: the key switches it to
the PackagedAuto mode, then opens it.

### Holder mode

Sneak and right click with the wireless terminal to edit a recipe holder with no network. Read
[Holder mode](Holder-mode).

## Where to look next

For a short description page in game, press the JEI usage key on either item. The wiki continues
with [The editor](The-editor).
