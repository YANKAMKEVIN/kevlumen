# KevLumen natif

KevLumen en **Kotlin Multiplatform + Compose Multiplatform** : une seule base de code Kotlin pour Android et iOS,
rendue nativement (Skia, 120 Hz), avec les vibrations, les sons et les gestes du système. Le portage suit le
modèle du jeu pilote KevAwalé (guide de portage KMP).

L'appli Capacitor (`android/`, `ios/`) reste en place tant que la version native n'a pas fait ses preuves ;
les deux s'installent côte à côte (`dev.kevin.kevlumen` et `dev.kevin.kevlumen.natif`).

## Essayer

- **Android** : à chaque fusion dans `main`, la CI publie `kevlumen-natif.apk` dans la release `natif-vX.Y.Z`
  (signé avec la clé de Kevin, R8, release) :
  [dernière version](https://github.com/yankamkevin/kevlumen/releases?q=natif).
- **iOS** : sans compte Apple Developer, l'appli est compilée et lancée sur simulateur en CI uniquement.
- **Bureau** (développement) : `./gradlew :composeApp:run` ouvre le jeu dans une fenêtre.

## Modules

| Module | Rôle | Plateformes |
|---|---|---|
| `kit:core` | Socle réutilisable, Kotlin pur : sauvegarde versionnée (somme FNV-1a, copie de secours, migrations), pile d'écrans | JVM, iOS |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons (SoundPool, AVAudioPlayer), stockage, retour Android, glisser du bord iOS, écran allumé, plein écran | Android, iOS, bureau |
| `core` | Le jeu : domaine (optique des rayons, règles d'un niveau, solveur, progression, cas d'usage), les 30 niveaux, et données (sauvegarde) | JVM, iOS |
| `composeApp` | Présentation (ViewModels, état d'écran) et interface Compose partagée : plateau dessiné au trait près du jeu web | Android, iOS, bureau |
| `androidApp` | Coquille Android : écran de démarrage, bord à bord, signature | Android |
| `iosApp` | Coquille SwiftUI générée par XcodeGen (`project.yml`) | iOS |

Architecture propre (domain / data / presentation / ui / di), MVVM, Koin, textes dans
`composeResources/values/strings.xml`, espacements en jetons (`ui/theme/Spacing.kt`).

## Le jeu web comme spécification

Le jeu web reste la référence.

- `npm run natif:fixtures` écrit dans `spec/` ce que fait le code TypeScript : les rayons de tous les niveaux
  (départ, solution, plateaux intermédiaires), des centaines de coups scriptés avec leurs captures, la solution
  de chaque niveau rejouée coup par coup, le solveur, la progression et la sauvegarde octet pour octet.
- `npm run natif:niveaux` écrit les 30 niveaux en Kotlin (`core/.../domain/levels/LevelData.kt`).
- `npm run natif:sons` rend le synthé WebAudio du jeu en fichiers WAV (mêmes sons, même ambiance).

Les tests de conformité Kotlin (`core/src/jvmTest`) exigent le même résultat, et la CI web
(`tests/unit/natif-fixtures.test.ts`) vérifie que `spec/` et `LevelData.kt` sont à jour.

La sauvegarde native est le format web v3 plus ce qui est propre aux applis : réglages (musique, effets,
vibrations, symboles de couleur), récompenses (indices offerts, coffres ouverts) et série de jours joués.
Version 5, avec migration des versions 1 à 4.

Chaque couleur de base porte aussi une forme (rouge : triangle, vert : carré, bleu : rond) dessinée sur
les sources, les filtres, les cristaux et les rayons, pour que rien ne se lise par la couleur seule.
Un coffre s'ouvre tous les 10 niveaux réussis (3 indices offerts, sans coût en étoiles) et chaque jour
joué de suite en offre un de plus.

## Qualité

- `./gradlew ktlintCheck detekt` : style et analyse statique.
- `./gradlew :core:jvmTest :kit:core:jvmTest koverVerify` : domaine, conformité, couverture ≥ 90 %.
- `./gradlew :composeApp:desktopTest` : ViewModels, navigation, mise en page, et parcours d'interface où les
  30 niveaux sont joués au doigt (réserve, cases, rotations) jusqu'à « Lumière éternelle ».
- CI (`.github/workflows/natif.yml`) : tout ce qui précède, APK release lancé sur émulateur, parcours
  instrumenté (les 30 niveaux, indice, retour système, captures), tests Kotlin/Native et lancement sur
  simulateur iPhone.

## Écarts assumés

- **Navigation en Kotlin pur** (`AppNavigator` sur `kit:core` `BackStack`) plutôt qu'androidx.navigation.
- **Plateau dessiné hors de Compose** : l'état de chaque image (rayons dévoilés, cristaux, particules) vit dans
  `BoardScene` et les peintres de `ui/board`, comme le canevas du jeu web ; Compose ne recompose pas à chaque image.
- **Commandes clavier et manette** du jeu web non reprises : l'appli se joue au doigt et au lecteur d'écran
  (chaque case et chaque pile de la réserve est un bouton décrit, avec l'action « Reprendre »).
