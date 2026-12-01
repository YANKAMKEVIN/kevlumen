# Kevlumen natif 1.6.0 (lot 1) : état « après » (1er décembre 2026)

Même téléphone et même méthode que `qa/avant/mesures.md` (branche `qa/kevlumen-audit-avant`) :
Galaxy A17, 1080 × 2340 px, 450 dpi, 384 × 832 dp, police système 1.0.
APK **debug** construit depuis `claude/project-thread-zlbh0n` (commit 82c8dad, versionCode 10600), installation neuve.
La version 1.5.0 publiée a dû être désinstallée d'abord (signatures différentes).

Un APK debug n'est ni optimisé (R8) ni signé comme la version publiée : les temps de lancement et la mémoire
ne se comparent pas à ceux de la 1.5.0 release. Les tailles, positions, contrastes et délais d'animation, si.

## Compilation et tests

Aucune correction n'a été nécessaire : le code Compose du lot 1 compile tel quel.

| Tâche | Résultat |
|---|---|
| `ktlintCheck`, `detekt` | réussis |
| `:kit:core:jvmTest` | 10 tests, 0 échec |
| `:core:jvmTest` | 50 tests, 0 échec |
| `:composeApp:desktopTest` | 51 tests, 0 échec |
| `:androidApp:assembleDebug` | réussi, APK de 19,7 Mo |
| `:androidApp:compileDebugAndroidTestKotlin` | réussi |
| `:composeApp:compileKotlinIosSimulatorArm64` | réussi |

Série complète : 5 min 29 s. Seul avertissement du compilateur : `BoardView.kt:185`, « Condition is always 'true' ».
Les tests instrumentés ont été compilés, pas exécutés sur le téléphone.

## Mesures, avant et après

| Mesure | Avant (1.5.0) | Après (1.6.0) |
|---|---|---|
| Titre : bouton principal | « Jouer » 220 × 50 dp, centre à 50 % | « Niveau 1 » doré 240 × 56 dp, centre à **72 %** |
| Titre : plus petite cible | 220 × 50 dp | 3 boutons icônes 48 × 48 dp |
| Titre : « KevLumen » | coupé sur deux lignes | une ligne, 348 dp de large sur 384 |
| Titre : sous-titre | coupé sur deux lignes | une ligne |
| Victoire : bouton principal | 220 × 50 dp, centre à 60 % | doré 240 × 56 dp, centre à **75 %** |
| Victoire : bouton secondaire | 220 × 50 dp | 220 × 50 dp, centre à 82 % |
| Jeu : boutons du haut | 44 × 48 dp, 5 boutons | 48 × 48 dp, 4 boutons (le bouton son a disparu) |
| Jeu : part du plateau | 43 % de la hauteur | 43 % (inchangé) |
| Jeu : cases | 71 / 59 / 51 dp (5, 6, 7 de côté) | inchangé |
| Aide : « Compris » | 220 × 50 dp | doré 240 × 56 dp |
| Réglages : cibles | lignes 287 × 48, curseurs 307 × 44 | inchangé ; « Effacer la progression » à 4 dp de la barre système |
| Dernière pièce → bouton « Niveau suivant » | environ 2,1 s | environ **2,0 s** |
| Saccades (`gfxinfo`) au repos | 0 sur 612 | 0 sur 614 |
| Saccades en manipulant | 0 sur 512 | 0 sur 658 |
| Lancement `am start -W` à froid | 385, 327, 340 ms (release) | 1387, 1375, 1330 ms (debug, non comparable) |
| Icône → titre affiché | 0,8 s (release) | 1,5 s (debug, non comparable) |
| Touchers avant le premier geste | 1 | 1 |
| Mémoire PSS | 158 Mo sur le titre (release) | 261 Mo après 12 niveaux (debug, non comparable) |

## Contrastes

| Élément | Fond | Texte ou trait | Contraste | Avant |
|---|---|---|---|---|
| Texte du bouton doré (titre et victoire) | `#FFD06E` | `#07060F` | **13,9:1** | 3,4:1 (« Jouer ») |
| Bouton doré sur le fond de l'écran | `#0F1D2C` | `#FFD373` | 12,0:1 | sans objet |
| Dégradé du bouton doré | de `#FFE095` (haut) à `#FFC350` (bas) | | | |
| Phrase dorée de la victoire | `#0E0C1D` | `#FFD36B` | 13,6:1 | sans objet |
| « Coffre dans 9 niveaux » | `#100E22` | `#9A96AB` | 6,6:1 | sans objet |
| Titre : série du jour (doré) | `#15112B` | `#FFD36B` | 12,9:1 | sans objet |
| Titre : libellés sous les icônes | `#1C1528` | `#8F8A9E` | 5,3:1 | sans objet |
| Bulle d'indice | `#16122D` | `#EFEAFF` | 15,4:1 | sans objet |
| Cristal bleu éteint (avec sa forme) | `#1A162F` | `#6479BB` | 4,2:1 | 2,3:1 |
| Cristal rouge éteint (avec sa forme) | `#1A1630` | `#A84F65` | 3,3:1 | 2,3:1 |
| Case vide sur le fond du plateau | `#19162F` | `#110D26` | 1,1:1 | 1,1:1 |
| Cadenas d'une tuile verrouillée | `#141028` | `#242139` | 1,2:1 | 1,2:1 |

## Ce qui est corrigé par rapport à « avant »

- Titre et sous-titre tiennent sur une ligne.
- Un seul bouton principal, doré, dans la zone du pouce, sur le titre, la victoire et l'aide.
- Le bouton principal annonce le niveau (« Niveau 1 », puis « Niveau 12 »).
- Boutons du haut du jeu à 48 dp.
- Cristaux éteints plus lisibles (4,2:1 et 3,3:1).
- Victoire : une phrase qui explique les étoiles, une barre de coffre, le coffre s'ouvre au niveau 10 (+3 indices).
- Titre après une partie : « Série de 1 jour · 3 indices offerts ».
- Indice : la bulle du haut explique ce qu'il faut au cristal, le cristal visé est cerclé, la case conseillée est en pointillés.
  La bulle remplace la bulle d'aide et ne masque pas le plateau.

## Défauts visibles

1. **Barre de navigation système toujours gris clair** (48 dp) sur tous les écrans.
2. **Formes sur les rayons peu utiles** (`zoom-niveau9-formes-sur-rayons`) : une seule petite forme par rayon,
   d'environ 4 dp, posée à côté du rayon près de la source. Elle se lit comme un point parasite.
   Quand deux rayons se superposent (niveau 9, rouge et bleu), le rayon magenta ne porte aucune forme au milieu.
3. **Source blanche trop chargée** (`zoom-niveau12-source-blanche`) : triangle, carré et rond se touchent dans le disque,
   et les trois mêmes formes en minuscule sous le rayon.
4. **Victoire : le plateau transparaît sous le texte**. Au niveau 10, des formes et des rayons passent derrière
   « Niveau 10 · 6 coups » et « Coffre dans 10 niveaux » ; au niveau 9, des miroirs coupent la rangée d'étoiles.
5. **Victoire du niveau 10** : « Coffre ouvert : +3 indices offerts » est suivi d'une barre vide et de
   « Coffre dans 10 niveaux ». La récompense n'est pas mise en scène (pas de coffre, pas d'animation visible sur la capture).
6. **Accessibilité** : la barre de coffre annonce « 1 niveaux réussis sur 10 » (pluriel fautif).
7. **Délai de victoire presque inchangé** : 2,0 s avant de pouvoir toucher « Niveau suivant ».
8. **Titre de victoire toujours serré** sur deux lignes (« Lumière rétablie » : l'accent touche la ligne du dessus).
9. **Rayons animés du titre** : ils traversent encore « KevLumen » et le sous-titre. « KevLumen » occupe 348 dp sur 384,
   il reste 18 dp de marge de chaque côté.
10. **Icône « Comment jouer »** du titre : un glyphe peu reconnaissable (ni point d'interrogation ni livre).
    Les libellés sous les icônes ne font pas partie de la zone touchable.
11. **Grand vide au milieu du titre** : entre le sous-titre (31 %) et le bouton (68 %), seul le cristal de fond, sombre.
12. **Miroir et séparateur toujours presque identiques** dans la réserve.
13. **Grille et cadenas toujours aussi peu contrastés** (1,1:1 et 1,2:1).
14. **Écran de jeu inchangé** : plateau à 43 % de la hauteur, deux vides de 83 et 93 dp, pièce tenue décalée de 0,7 case.
15. **Réglages** : « Effacer la progression » colle à la barre système (4 dp), il faut que la page défile ou soit plus compacte.
16. **Aide** : les trois formes sont expliquées par une phrase, sans dessin ; l'icône de la source montre les trois formes serrées.
17. **Pastille du nombre d'indices offerts** (« 3 ») sur le bouton d'indice : elle déborde du coin du bouton, tout près du bord de l'écran.
18. **Texte d'indice évident au premier niveau concerné** : « Ce cristal est vert : il lui faut du vert, et rien d'autre.
    Aucune lumière ne l'atteint encore. »

Rien à signaler : aucun plantage, aucun texte tronqué par des points de suspension, aucune saccade mesurée.

## Limites

- Niveaux 1 à 11 joués par script (solutions de `spec/niveaux.json`), indice demandé au niveau 3, niveau 12 commencé.
- Son et vibrations non évalués (téléphone en silencieux). L'interrupteur « Symboles de couleur » a été capturé, pas basculé.
- La série de jours et le cadeau de série ne peuvent pas se vérifier en une séance.
