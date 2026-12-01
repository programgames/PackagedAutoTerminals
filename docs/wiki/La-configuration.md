# La configuration

Le fichier est `config/packagedautoterminals.cfg`. Tu peux aussi le changer dans le jeu : ouvre
Mod Options, puis PackagedAuto Terminals, puis Config.

| Entrée | Défaut | Effet |
|---|---|---|
| `refreshTicks` | 20 | Intervalle entre deux lectures du réseau, en ticks, de 5 à 200. Le terminal n'envoie un paquet que si le contenu change. |
| `pullHolderFromNetwork` | true | Prend un porte-recettes vierge sur le réseau ME quand tu enregistres une recette dans une machine qui n'en a pas. À `false`, le terminal te demande d'en poser un toi-même. Le bouton d'une ligne de groupe prend un porte-recettes avec les deux valeurs, car un clic sur ce bouton est ta propre décision. |
| `portableEncoder` | true | Autorise le [mode holder](Le-mode-holder). |
| `machinesTab` | true | Affiche l'onglet Machines et son rapport. |
| `highlightSeconds` | 15 | Durée du marquage des machines par l'épingle, en secondes, de 3 à 120. |
| `wirelessPowerPerTick` | 1.0 | Énergie consommée par le terminal sans fil, en AE par tick, de 0 à 1000. À 0, le terminal sans fil est gratuit. |
| `wutModeId` | 41 | Identifiant du mode du terminal dans le Wireless Universal Terminal d'AE2WUT, de 0 à 127. Change-le seulement en cas de conflit avec un autre mod. Un changement demande un redémarrage. Les terminaux universels assemblés avant le changement gardent l'ancien identifiant. |

## Quel côté décide

Sur un serveur, le fichier du serveur décide `refreshTicks`, `pullHolderFromNetwork`,
`portableEncoder`, `machinesTab` et `wirelessPowerPerTick`. Chaque joueur règle
`highlightSeconds` pour son propre écran. `wutModeId` doit être le même sur le serveur et sur
chaque client.
