# Configuration

The file is `config/packagedautoterminals.cfg`. You can also change it in game: open Mod Options,
then PackagedAuto Terminals, then Config.

| Entry | Default | Effect |
|---|---|---|
| `refreshTicks` | 20 | Interval between two scans of the network, in ticks, from 5 to 200. The terminal sends a packet only when the contents change. |
| `pullHolderFromNetwork` | true | Takes a blank Package Recipe Holder from the ME network when you save a recipe into a machine that has none. At `false`, the terminal asks you to insert one yourself. The button of a group row takes a holder with both values, because a click on it is your own decision. |
| `portableEncoder` | true | Allows [holder mode](Holder-mode). |
| `machinesTab` | true | Shows the Machines tab and its report. |
| `highlightSeconds` | 15 | How long the pin marks the machines in the world, in seconds, from 3 to 120. |
| `wirelessPowerPerTick` | 1.0 | Energy that the wireless terminal draws, in AE per tick, from 0 to 1000. At 0, the wireless terminal is free. |
| `wutModeId` | 41 | Mode id of the terminal inside the AE2WUT Wireless Universal Terminal, from 0 to 127. Change it only on a conflict with another mod. A change needs a restart. Universal terminals assembled before the change keep the old id. |

## Which side decides

On a server, the file of the server decides `refreshTicks`, `pullHolderFromNetwork`,
`portableEncoder`, `machinesTab` and `wirelessPowerPerTick`. Each player sets `highlightSeconds`
for their own screen. `wutModeId` must be the same on the server and on every client.
