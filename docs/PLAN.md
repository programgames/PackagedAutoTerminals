# Action plan

> Approved on 2026-09-12. No batch starts before the previous one is validated.
> Each batch ends with a criterion observable in game.

## Batch 0 — Clear the unknowns ✅ done

| Question | Answer |
|---|---|
| Does a mod already provide this terminal? | **No.** Nothing on 1.12.2. `Extended Terminal` exists but targets 1.20/1.21 and does not touch PackagedAuto |
| Upstream licence of PackagedAuto | **MIT** — compile dependency and API reuse with no obstacle, with attribution |
| How to get AE2UEL to compile against | **CurseMaven** as first choice. Fallback: local jar in `libs/`, already present on the machine (`ae2-uel-v0.56.5.jar.bak`). No official Maven repository found |
| Does Cleanroom add risk? | **No.** Confirmed by the player: every mod of the pack also runs on Forge. MeatballCraft works on Forge or Cleanroom, with no impact |

Still open: **Q1** (URL of the player's AE2UEL fork) and **Q3** (public or private
repository). Still to verify in the code, at the start of batch 1: generic walk over the grid
nodes, exact effect of `setPatternStack()`, behaviour of the `Packager Extension`.

## Batch 1 — Skeleton and dev environment ✅ done on 2026-09-12

Git repository, `build.gradle`, pinned dependencies, `mcmod.info`, empty main class,
populated `run/mods`.

**Result**: `gradlew setupDecompWorkspace`, `gradlew build` and `gradlew runClient` pass. The
dev client loads **17 mods**, including `PackagedAuto Terminals 1.12.2-0.1.0`. The log does
show `pre-init` then `init`.

**Three code points verified along the way**, recorded in `docs/PACKAGEDAUTO-MODEL.md`
section 7:

1. The Recipe Holder sits in **slot 10** of the Packager.
2. Writing that slot calls `updatePatternList()`, which calls `postPatternChange()`.
   **The most fragile point of the project is therefore settled before a single line of GUI
   was written.** Rule that follows: always rewrite the stack, never edit its NBT in place.
3. Discovery goes through `IGrid.getMachinesClasses()` then `getMachines(cls)`, without
   knowing any addon class at compile time.

**Constraint D20 proven**: a probe compiled against the AE2 internal classes
(`AbstractPartTerminal`, `AEBasePoweredItem`). The `flatDir` + `deobfProvided` setup holds.

**Left for you**: open the "Mods" menu of the already running client, and check the
`PackagedAuto Terminals` line. Then the load test in the real Cleanroom instance, with the
jar from `build/libs/`.

## Batch 2 — Read only, wired terminal ✅ done on 2026-09-12

Discovery of the `IPackageProvidingMachine` instances on the grid. Server-side snapshot.
Packet to the client. GUI listing the machines and their recipes. No writing.

**Result**: the terminal is placed on an ME cable, opens, and shows the Packager, its state,
then its recipe with the `Processing` type. Tooltip on hover, scrollbar in place.

**R2 measurement**: **344 bytes** for one machine and one recipe. Chunk splitting therefore
remains unnecessary. The measurement on a loaded network must be redone before closing
revision R2.

### What this batch cost, and why

Seven defects, all caused by unverified assumptions about the API of another mod:

| Defect | Cause |
|---|---|
| the item would not place | `IPartItem` alone is not enough; `onItemUse` must be redirected to `PartPlacement` |
| the screen would not open | `AEBaseContainer` refuses a vanilla `Slot`; it requires an `AppEngSlot` |
| the screen closed itself | the `TileEntity` constructor called with `null` |
| translations missing | no `pack.mcmeta`; Forge applied the pre-1.11 rules |
| broken background sheet | an AE2 band reused without looking at it; it was a search field |
| overlapping text | two lines inside an 18 pixel row |
| stale code at launch | FML loads the mod from the jar, not from the classes |

**Rule that follows, and that holds for the next batches**: never assume the behaviour of an
AE2 class. Read it with `javap`, or read the upstream source, before using it. The first six
defects would have been avoided by ten minutes of reading.

## Batch 3 — Writing ✅ done on 2026-09-13

Editor driven by `IRecipeType.getEnabledSlots()`, `getSlotColor()`, `canSetOutput()`.
Encoding through `IRecipeInfo.generateFromStacks()`, on the server. Validation through
`isValid()`. Write into the holder, then republish the AE2 patterns.

**Done when**: I add, edit and remove a recipe from the terminal, and AE2 sees the change
without me touching the block.

## Batch 4 — JEI and comfort ✅ written on 2026-09-13, tested in game by 2026-10-01

`IRecipeType.getRecipeTransferMap(IRecipeLayout, String)` already exists in the API. The JEI
transfer is therefore cheap, **provided** the editor is a real `Container` with ghost slots
indexed like the Encoder ones. Search, filters, sorting.

**Done when**: the JEI "+" button fills the terminal editor.

## Batch 5 — "Machines" tab and diagnostic ✅ written on 2026-09-13, tested in game by 2026-10-01, except the orphan recipe warning

Mapping table `recipe type → crafter class`, one per integration module. List of the
crafters, `isBusy()` state, warning about orphan recipes.

**Done when**: I encode an Ultimate recipe without placing an Ultimate Crafter, and the
terminal reports it.

## Batch 6 — Wireless terminal — 1 to 2 sessions

Powered item, `IWirelessTermHandler`, registration in the registry, range, energy.

**Done when**: the terminal works remotely and cuts out when out of range.

## Batch 7 — Integration, polish, release 🔶 partly written

AE2WUT with a **configurable** mode id, Baubles, `fr_fr`, GitHub workflow, `CHANGELOG.md`,
final test in the real instance.

**Indicative total: 10 to 16 sessions.**

---

## The most fragile point of the project

It is neither the GUI nor the network. It is **republishing the patterns after a write**. If
`setPatternStack()` does not notify the grid correctly, AE2 keeps a stale view. The player
sees their change on screen, with no effect on their crafts.
This point is verified at the start of batch 1, never at batch 3.


---

## State as of 2026-10-01

| Batch | State |
|---|---|
| 0, 1, 2, 3, 4 | tested in game |
| 5 — "Machines" tab and diagnostic | tested in game, except the orphan recipe warning (`docs/TESTING.md` F4 🆕) |
| 6 — wireless terminal | tested in game |
| 7 — integration, polish, release | AE2WUT and the opening key written and tested; Baubles not started |

Eight public releases shipped: `0.1.0-beta.1` to `0.1.0-beta.7`, then `0.1.0-beta.11`.
Versions `0.1.0-beta.8` to `0.1.0-beta.10` were never published. The test protocol of
`docs/TESTING.md` passes from group A to group H1.

### What is left, by value

1. **Publish on CurseForge.** The metadata, the logo, the update file and the release
   workflow are in place. The project page and the two secrets are not.
2. **Holder mode**, decision D43: the wireless terminal edits one recipe holder, or a pair,
   with no ME network. Asked by a tester. Coded on 2026-10-25; tests in `docs/TESTING.md`
   group O, not run yet.
   **Scale every recipe**, decision D44, asked by the same tester, coded the same day; tests in
   group P, not run yet.
3. **Baubles**, so the wireless terminal sits in a bauble slot.
4. **Duplicate a recipe** in the editor. To encode a variant, the player retypes everything.
5. **The R2 measurement**: the size of the snapshot packet on a loaded network. Measured on
   2026-11-25 by `SnapshotSizeTest`, against the 2 097 152 counted bytes the client accepts:
   the limit was **27 pairs** of 2 machines with 20 processing recipes each, while every machine
   of a pair sent its own copy of the recipes. Since each distinct recipe list travels once, the
   limit is **52 pairs** (2 064 982 counted bytes). Past 2 000 000 counted bytes (50 pairs), the
   server sends the size instead of the snapshot, and the terminal says so. The player's
   network, 20 machines and 110 recipes, counts 226 912 bytes, 10 % of the limit.
6. **Gases**, which need a format nobody has verified in game.
7. **The 1.16 port**, described in `docs/PORTING.md`.
