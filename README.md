# KevLumen

Un puzzle de lumière à jouer dans le navigateur, à la souris, au doigt, au clavier ou à la manette.
Fais glisser des miroirs, des séparateurs, des prismes et des filtres pour guider des rayons colorés jusqu'aux cristaux.

![KevLumen](captures/aurore_ordi.png)

## Jouer

En ligne : https://yankamkevin.github.io/kevlumen/ (publié par la CI à chaque fusion sur `main`, voir plus bas).

En local (Node 20 ou plus) :

```bash
npm ci
npm run dev        # serveur de développement Vite, rechargement à chaud
npm run build      # construit le jeu dans dist/
npm run preview    # sert dist/ sous /kevlumen/, comme GitHub Pages
```

## Identité : le banc d'optique

L'interface est fabriquée avec ce dont le jeu parle : un banc d'optique de laboratoire.

- **Matière** : table optique noire mate (`#0B0B0D`) percée d'un trou tous les 24 px, bordée de réglets gravés (un trait tous les 8 px, un long tous les 40 px). Coins usinés (2 px), aucun verre flouté.
- **Lettrage** : Syncopate (titres, boutons, numéros ; Apache 2.0, embarquée dans `src/assets/fonts/` avec sa licence) et Outfit (texte).
- **Bouton** : un rayon réfracté. Un rayon blanc arrive de la gauche, traverse une lame de verre à faces parallèles (le libellé) et ressort décalé ; le bouton principal est la lame éclairée, qui disperse la lumière en trois raies.
- **Code couleur** (le spectre du prisme) : blanc = action principale ; bleu `#3DA5FF` = se repérer (niveaux, notice, consigne, focus) ; jaune `#FFD23F` = indice ; rouge `#FF4D6D` = recommencer, erreur. Les étoiles d'un niveau sont ses trois **raies** (rouge, jaune, bleu).
- **Vocabulaire** : « Allumer » (au lieu de « Jouer »), « Notice » (au lieu de « Comment jouer »).
- **Mouvement** : au repos, un éclat de lumière parcourt le rayon incident du bouton principal et du montage du titre, puis les raies s'avivent (4,2 s, `transform` et `opacity` seulement ; coupé avec « Effets réduits »).

Le code est dans `src/habillage/` (CSS : `banc`, `titre`, `menus`, `hud`) et `src/view/theme.ts` (teintes du canvas, contrastes).

## Visuels
L'affiche (montée en diapositive sur le banc de l'écran titre) et le fond de chacun des 6 chapitres sont peints avec Codex (`src/assets/art/`, WebP). Les prompts sont dans `tools/art/prompts.json` ; `tools/art/generer.sh` les génère et `tools/art/finir.py` les recadre et les exporte. Le centre des fonds reste sombre pour laisser le plateau lisible. Sans eux, la table optique nue prend le relais (`src/view/background.ts`).

## Règles

- **Source** : émet un rayon coloré.
- **Cristal** : s'allume quand il reçoit *exactement* sa couleur. Les couleurs s'additionnent : rouge + vert = jaune, rouge + bleu = magenta, vert + bleu = cyan, les trois = blanc.
- **Miroir** : renvoie la lumière à angle droit. Touche-le pour le faire pivoter.
- **Séparateur** : laisse passer le rayon et le reflète en même temps.
- **Prisme** : décompose la lumière (rouge à gauche, vert tout droit, bleu à droite). Il ne prend la lumière que par l'arrière.
- **Filtre** : ne laisse passer que sa couleur.
- **Cristal d'ombre** : doit rester dans le noir.

## Contenu

- 30 niveaux en 6 chapitres : Reflets, Séparateurs, Filtres, Prismes, Ombres, Aurore.
- Indices, annuler, recommencer, raies (les étoiles du jeu : trois par niveau, une de moins par indice) et progression sauvegardée dans le navigateur.
- Partie en cours gardée pour chaque niveau : on quitte quand on veut, on retrouve le plateau où on l'a laissé (l'indice déjà pris reste compté).
- Jeu complet au clavier : flèches pour viser une case, `1`–`9` pour prendre une pièce de la réserve, `Entrée`/`Espace` pour la poser ou tourner la pièce visée, `Suppr` pour la reprendre, `H` indice, `R` recommencer, `Ctrl+Z` annuler, `Échap` pour lâcher ou fermer un écran. Chaque action est annoncée aux lecteurs d'écran. Une touche gardée enfoncée n'agit qu'une fois (seules les flèches se répètent).
- Jeu complet à la manette (disposition standard) : croix ou stick gauche pour viser une case ou passer d'un bouton à l'autre dans les écrans, `A` poser, tourner ou appuyer, `LB`/`RB` pièce précédente/suivante de la réserve, `X` reprendre, `Y` indice, `Select` annuler, `Start` liste des niveaux, `B` lâcher ou fermer. Pas de « recommencer » à la manette (il ne s'annule pas).
- Réglage « Effets réduits » sur l'écran titre (moins d'éclats, pas de poussières ni d'animations décoratives) ; activé d'office si le système demande moins d'animations.
- Ambiance sonore douce générée en direct (aucun fichier audio).

## Technique

Version 1.5.0 (affichée sur l'écran titre). TypeScript strict, construit par Vite (base relative : le même build marche à la racine et sous `/kevlumen/`).

```
src/
  engine/   moteur pur, sans DOM ni son : testé sous Node
    types.ts      types (pièces, niveaux, rayons)
    sim.ts        propagation des rayons et condition de victoire
    puzzle.ts     une partie : poser, prendre, tourner, annuler, indices, victoire (événements)
    progress.ts   étoiles, déblocage, niveau suivant
    save.ts       sauvegarde versionnée et migrations
    solver.ts     solveur indépendant des solutions enregistrées
    levels.ts     les 30 niveaux et les 6 chapitres (données)
  view/     dessin sur canvas
    state.ts, layout.ts, anim.ts, color.ts   état de la vue, mise en page, animations (sans DOM, testés)
    describe.ts   le plateau en mots (lecteurs d'écran), déplacement du curseur clavier (sans DOM, testé)
    pad.ts        manette : boutons à l'appui, directions répétées, bouton voisin d'un écran (sans DOM, testé)
    fx.ts         niveau d'effets (« Effets réduits »)
    theme.ts      teintes du banc d'optique pour le canvas, contrastes (sans DOM, testé)
    frame.ts      boucle d'affichage, détection de la victoire, pause onglet caché
    pieces.ts, beams.ts, board.ts, particles.ts, background.ts
  habillage/  l'identité « banc d'optique » en CSS : banc (matière, lettrage, boutons), titre, menus, hud
  app/      application : écrans, gestes (input.ts), clavier (keyboard.ts), manette (manette.ts), son, sauvegarde du navigateur, visuels
  main.ts   point d'entrée
```

Perf mobile : devicePixelRatio plafonné à 2, lueurs pré-rendues (aucun dégradé créé pendant une image), particules recyclées et plafonnées, boucle et son arrêtés quand l'onglet est caché, réserve à portée de doigt (cases ≥ 52 px, pièce tenue décalée au-dessus du doigt).

## Sauvegarde

Clé `kevlumen.sauvegarde` dans le navigateur : `{ version: 3, done: { niveau: étoiles }, settings: { sound, reducedFx }, parties: { niveau: { placed, rot, moves, hints } } }`.
`reducedFx` vaut `null` tant que le joueur n'a rien choisi (on suit alors le système). `parties` garde la partie en cours de chaque niveau ; elle est réécrite à chaque coup, effacée à la victoire ou quand on recommence, et revérifiée contre le niveau au chargement (une partie incohérente ou abîmée est écartée seule, la progression reste).
Tout changement de format incrémente `SAVE_VERSION` et ajoute une étape à `MIGRATIONS` (`src/engine/save.ts`) ; une sauvegarde migrée est réécrite tout de suite.
Une sauvegarde abîmée ou d'une version plus récente est mise de côté sous `kevlumen.sauvegarde.abimee`, jamais écrasée. Un stockage bloqué ou plein ne casse pas le jeu.
L'ancien format (`kevlumen_v1`) est repris automatiquement une fois, puis effacé.

## Dossier `outils`

Les outils qui fabriquent les niveaux (TypeScript, lancés avec `vite-node`), branchés sur la simulation du jeu (`src/engine/sim.ts`) :

- `chapitres.ts` : la recette de chaque niveau (nom, aide, configuration, difficulté visée) ;
- `gen.ts` : le générateur (sources, pièces sur les rayons, cristaux, cristaux d'ombre) ; `compter.ts` : compte les solutions ;
- `build.ts` : garde les candidats à peu de solutions et choisit le niveau ;
- `npm run niveaux -- 12` écrit `outils/out/12.json`, à recopier dans `src/engine/levels.ts` ;
- `npm run niveaux:verifier` refabrique les 30 niveaux et vérifie qu'ils sont identiques à ceux du jeu (environ 3 minutes ; la CI le fait à chaque PR, les tests unitaires en refabriquent 12).

## Tests

```bash
npm run typecheck   # TypeScript strict
npm test            # Vitest : ~340 tests unitaires
npm run coverage    # les mêmes, avec seuils de couverture bloquants (moteur, vue sans DOM)
npm run build
npm run e2e         # Playwright sur le build : fumée + partie complète + clavier + manette + habillage ; captures dans test-results/
npm run check       # tout, dans l'ordre de la CI
```

- **Unitaires** (`tests/unit`) : rayons (miroir, séparateur, filtre, prisme, ombre, couleurs), règles d'une partie (poser, reprendre, tourner, annuler, indices, victoire), progression, sauvegarde (abîmée, trop récente, stockage bloqué ou plein, migrations, ancien format), mise en page sur trois écrans, animations. Chacun des 30 niveaux est **résolu par le solveur** sans regarder la solution enregistrée, et chaque solution enregistrée est vérifiée. Un parcours complet joue les 30 niveaux avec la sauvegarde relue après chacun. Des règles de structure vérifient que le moteur reste pur et qu'aucun fichier ne dépasse 400 lignes.
- **Fumée** (`npm run smoke`) : le jeu joue tout seul sur ordinateur, iPhone SE et Pixel 7 couché ; échoue sur toute erreur console, un bouton hors écran, une page qui déborde ou une chute d'images/s.
- **Clavier et accessibilité** (`npm run clavier`) : 6 niveaux variés résolus sans souris, focus des écrans, Échap, zone lue par les lecteurs d'écran, partie en cours retrouvée après rechargement (indice compris), parties abîmées écartées, annuler pendant un glisser, « Effets réduits » (moins d'éclats mesurés, réglage gardé, suit le système), interrupteur au doigt sur iPhone SE.
- **Manette et gestes interrompus** (`npm run manette`) : une manette simulée parcourt le titre, l'aide, la liste des niveaux et gagne le niveau 1 ; un bouton gardé enfoncé n'agit qu'une fois ; pas de curseur du clavier après un clic ou un toucher sur « Allumer » ; un toucher ou un glisser interrompu par le système (pointercancel) ne tourne ni ne déplace rien ; Entrée maintenue ne pose la pièce qu'une fois.
- **Habillage** (`npm run habillage`) : sur 360 × 800, 320 × 568 et téléphone couché, verbe « Allumer », Syncopate chargée depuis le jeu, cibles tactiles d'au moins 48 px, texte d'au moins 12 px, rien qui déborde, aucun calque décoratif sous le doigt, raies de victoire, animations coupées si le système le demande. Les tests unitaires (`tests/unit/habillage.test.ts`) vérifient la palette, les contrastes AA et l'absence des composants proscrits.
- Les serveurs des tests prennent un port au hasard entre 5200 et 5999 et vérifient que la page servie est bien KevLumen (machine partagée).
- **Partie complète** (`npm run partie`) : les 30 niveaux résolus à la souris par de vrais glisser-déposer, écran de victoire et étoiles, réglage du son et progression relus après rechargement, ancien format repris, sauvegarde abîmée, pause quand l'onglet est caché, DPR plafonné sur un écran dense ; puis 3 niveaux au doigt sur iPhone SE.

## CI et publication

`.github/workflows/tests.yml`, sur chaque PR et chaque push sur `main` : types, tests unitaires avec seuils de couverture, build, puis fumée, partie complète, clavier, manette et habillage dans Chromium. Tout échec bloque.
Reste à régler par le propriétaire du dépôt : rendre ces vérifications obligatoires avant fusion (*Settings > Branches > main*).
Sur `main`, si tout passe, le build est publié sur GitHub Pages (réglage à faire une fois dans le dépôt : *Settings > Pages > Source : GitHub Actions*).

## À décider par Kevin

- Rendre les vérifications de la CI obligatoires avant fusion (*Settings > Branches > main*).
- « Recommencer » remet aussi à zéro les indices déjà pris (une étoile perdue redevient gagnable) : garder ou non ?
- Texte d'aide du niveau 1 (« Fais glisser le miroir… ») : l'adapter quand on joue au clavier ou à la manette ?
- Manette : un bouton pour « Recommencer » (volontairement absent, car il ne s'annule pas) ?

## Appli Android

KevLumen existe aussi en appli Android (Capacitor) : plein écran, icône et écran de démarrage tirés de l'illustration du titre, polices et images embarquées (aucune connexion nécessaire).

- **Télécharger** : [kevlumen.apk](https://github.com/yankamkevin/kevlumen/releases/latest/download/kevlumen.apk) (dernière version publiée).
- **Bouton retour** : comme Échap sur les écrans (aide, niveaux, victoire) ; sur le plateau, il ouvre la liste des niveaux (la partie en cours est gardée) ; au titre, il quitte l'appli.
- **Arrière-plan** : son coupé, plus aucune image ; tout reprend au retour.
- **CI** (`.github/workflows/android.yml`) : construction de l'APK, puis parcours au doigt sur un émulateur Android (`tests/e2e/android.mjs`, premier niveau résolu en glissant les pièces) ; à chaque fusion sur `main`, l'APK est publié dans les Releases (`android-v<version>`).

```bash
npm run mobile:sync     # build + contrôle de dist/ + copie dans android/
npm run mobile:apk      # APK de release (signé si les secrets ANDROID_KEYSTORE_* existent)
npm run mobile:icones   # régénère icônes et écran de démarrage (mobile/mobile.config.json)
npm run mobile:test     # parcours au doigt sur un Android branché (adb)
```

Signature : `bash mobile/creer-cle.sh kevlumen` crée la clé et l'enregistre dans les secrets GitHub (jamais dans le dépôt).

## Appli iOS

Le même jeu existe en appli iPhone et iPad (Capacitor), construite et lancée sur un simulateur iPhone à chaque PR (`.github/workflows/ios.yml`, `tests/e2e/ios.mjs`).

- **Usages d'iOS** : plein écran sans barre d'état, indicateur d'accueil discret (un premier glisser du bas ne quitte pas la partie par mégarde), interface hors de l'encoche et de la barre d'accueil (`env(safe-area-inset-*)`), pas de rebond de la page. Le **glisser depuis le bord gauche** fait ce que fait le bouton retour d'Android ; l'appli ne se ferme jamais d'elle-même (règle de l'App Store). En arrière-plan, la partie se met en pause.
- **Icône et démarrage** : `npm run mobile:icones-ios` (même source que l'icône Android).
- **Version** : `npm run mobile:ios` reprend la version de `package.json` (et le numéro de build, comme le versionCode d'Android).

```bash
npm run mobile:ios      # jeu construit -> ios/ (Mac avec Xcode pour la suite)
open ios/App/App.xcodeproj
```

**Ce qu'il reste à faire de ton côté (Kevin)** : sans compte Apple Developer (99 $ par an), l'appli n'est pas signée ; elle tourne sur le simulateur mais ne s'installe ni sur un vrai iPhone, ni sur TestFlight, ni sur l'App Store. Avec le compte, il faudra créer l'identifiant `dev.kevin.kevlumen` dans App Store Connect et ajouter aux secrets du dépôt le certificat de distribution et une clé d'API App Store Connect ; la CI pourra alors publier sur TestFlight.
