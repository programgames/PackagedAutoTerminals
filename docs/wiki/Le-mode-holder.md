# Le mode holder

Le mode holder modifie un Package Recipe Holder (porte-recettes) que tu portes sur toi. Il n'a
besoin ni d'un réseau ME, ni d'un lien, ni d'énergie.

Certaines machines tournent seules, hors de tout réseau ME. Le terminal ne les voit pas. Avant ce
mode, tu changeais leurs recettes devant un bloc Package Recipe Encoder. Maintenant, tu retires le
porte-recettes de la machine, et tu le modifies là où tu te trouves.

## Ouvrir le mode holder

- Accroupis-toi, puis fais un clic droit avec le terminal PackagedAuto sans fil. Pour ce mode, le
  terminal n'a besoin ni de lien ni de portée, et il ne consomme pas d'énergie.
- Ou fais un clic gauche sur l'icône de l'Encoder, dans la barre d'outils du terminal câblé ou du
  terminal sans fil.

Le serveur peut désactiver ce mode avec `portableEncoder`. L'écran dit alors « La modification des
porte-recettes à la main est désactivée sur ce serveur ».

## Les deux cases

À la place du groupe, l'éditeur montre deux cases : « Porte-r. » et « Jumeau ».

| Case | Usage |
|---|---|
| Porte-r. | Le porte-recettes que tu modifies. Ses recettes apparaissent dans la rangée d'onglets dès que tu le poses. |
| Jumeau | Facultative. Le porte-recettes de l'autre machine de la paire, par exemple l'Unpackager. |

Chaque case prend un seul porte-recettes.

## Modifier un porte-recettes

1. Retire le porte-recettes de la machine.
2. Ouvre le mode holder, puis pose le porte-recettes dans la case « Porte-r. ».
3. Pose le porte-recettes de la machine jumelle dans la case « Jumeau », si tu veux garder les deux
   listes égales.
4. Modifie les recettes comme dans l'éditeur normal. Save et Delete écrivent dans les deux
   porte-recettes à la fois.
5. Ferme l'écran. Les porte-recettes reviennent dans ton inventaire. Si ton inventaire est plein,
   ils tombent à tes pieds.
6. Remets chaque porte-recettes dans sa machine.

Si une sauvegarde met plus de vingt recettes dans un porte-recettes, l'éditeur refuse, et aucun des
deux porte-recettes ne change.

## Unir

Quand les deux porte-recettes diffèrent, l'écran dit « Les deux porte-recettes diffèrent : clique
sur Unir ». Le bouton Unir copie chaque recette manquante dans le porte-recettes qui ne l'a pas. Il
ne supprime rien. Un porte-recettes vierge dans la case « Jumeau » devient une copie du premier.

## Changer l'échelle

Le bouton `×N` marche aussi en mode holder. Il change les recettes des deux porte-recettes. Lis
[L'éditeur](L-editeur) pour les règles.
