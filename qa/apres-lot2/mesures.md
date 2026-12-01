# Kevlumen natif 1.6.0 (lot 2) : vérification sur Galaxy A17 (1er décembre 2026)

Même téléphone et même méthode que `qa/avant` et `qa/apres-lot1`. APK debug construit depuis
`claude/project-thread-zlbh0n` au commit c589d30, données effacées avant la séance.

**État de ce document : provisoire.** Les mesures chiffrées ci-dessous sont faites. La revue à l'œil des captures
(icônes, formes sur les rayons, victoire, séparateur) n'est pas encore faite : l'outil de lecture d'images ne
répondait plus au moment de la rédaction. Les captures et les zooms sont dans ce dossier pour être regardés.

## Compilation et tests

Aucune correction nécessaire. `ktlintCheck`, `detekt`, `:composeApp:desktopTest` (51 tests, 0 échec),
`:androidApp:assembleDebug`, `:androidApp:compileDebugAndroidTestKotlin` et
`:composeApp:compileTestKotlinIosSimulatorArm64` réussis en 8 min 32 s.
Avertissements : `BoardView.kt:185` (« Condition is always 'true' ») et trois usages sans opt-in de
`ExperimentalCoroutinesApi` dans `GameViewModelTest.kt` (lignes 265, 268, 290), en compilation iOS.

## Mesures

| Point | Lot 1 | Lot 2 |
|---|---|---|
| Barre de navigation (pixels sous y = 2205) | `#E7E7EA`, gris clair | couleur du fond de l'écran : `#0A0A25` (jeu, aide, réglages), `#0F091F` (niveaux), `#07060F` (victoire) |
| Éléments sous la barre (arbre d'accessibilité) | sans objet | aucun : le plus bas est « Effacer la progression », bas à 2193 px sur 2205 |
| Dernière pièce → bouton « Niveau suivant » | environ 2,0 s | environ **1,3 s** (niveau 12, film `film-niveau12-pose-a-victoire.jpg`) |
| Texte du bouton doré | 13,9:1 | 13,9:1 |
| Case vide sur l'interstice du plateau | 1,1:1 (`#19162F` sur `#110D26`) | 1,2:1 (`#221E35` sur `#110D26`) |
| Cadenas d'une tuile verrouillée | 1,2:1 | **14,1:1** (`#EEE9FE` sur `#1F1B33`) |
| Cristal bleu éteint | 4,2:1 | 4,0:1 |
| Cristal rouge éteint | 3,3:1 | 3,1:1 |
| Annonce du coffre (accessibilité) | « 1 niveaux réussis sur 10 » | « Coffre : 1 sur 10 » ; au niveau 10 : « Coffre ouvert » |
| Texte du premier indice (niveau 3) | « Ce cristal est vert : il lui faut du vert, et rien d'autre. Aucune lumière ne l'atteint encore. » | d'après `strings.xml` : « Ce cristal vert ne s'allume qu'avec du vert. Aucune lumière ne l'atteint encore : essaie la case entourée. » (à confirmer sur `11-indice-affiche-niveau3.png`) |

La victoire arrive maintenant avant la fin de la lecture de l'arbre d'accessibilité : le script de jeu a dû être adapté.

## Fichiers

- Captures plein écran réduites à 540 px : `03` titre, `04` niveaux, `05` à `07` niveau 1, `07b` victoire du niveau 10
  (coffre), `07d` victoire du niveau 12, `08` à `10h` niveaux 2 à 12, `11` indice, `12` aide, `13` réglages.
- Zooms : `zoom-hud` (boutons du haut, ampoule), `zoom-titre-icones`, `zoom-titre-serie` (flamme),
  `zoom-coffre`, `zoom-coffre-ouvert`, `zoom-niv9` et `zoom-niv12` (formes sur les rayons), `zoom-niv7`,
  `zoom-reserve` (miroir et séparateur), `zoom-cadenas`, `zoom-aide`.
