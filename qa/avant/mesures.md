# Kevlumen natif v1.5.0 : état des lieux « avant » (1er décembre 2026)

Mesures prises sur un Galaxy A17 (SM-A175F), APK publié `natif-v1.5.0` (`dev.kevin.kevlumen.natif`, versionCode 10500),
données effacées avant le premier lancement. Aucun code modifié.

- Écran : 1080 × 2340 px, 450 dpi, soit 384 × 832 dp (1 dp = 2,8125 px). Taille de police système 1.0, thème clair.
- Les tailles de cibles viennent de l'arbre d'accessibilité (`uiautomator dump`), les couleurs des pixels des captures.
- Les tailles de texte en sp sont celles du thème (`LumenType.kt`), recoupées avec la hauteur des lignes à l'écran.
- Captures réduites à 540 px de large ; originaux 1080 px dans `~/dev/top-jeux-qa/kevlumen-audit/avant/`.

## Chaîne de build

`./gradlew :composeApp:desktopTest :core:jvmTest` sur `main` (2feeb23) : **réussi en 113 s**, 71 tests verts
(38 `composeApp`, 33 `core`), 0 échec, 0 ignoré.
Il faut `ANDROID_HOME` (ou un `local.properties`) : sans lui, `settings.gradle.kts` n'inclut pas `composeApp`
et la commande échoue en 29 s avec « project 'composeApp' not found ». JDK utilisé : JBR 21 d'Android Studio.

## Lancement

| Mesure | Valeur |
|---|---|
| `am start -W`, à froid, 3 essais | 385, 327, 340 ms |
| Toucher de l'icône → écran titre affiché (film) | environ 0,8 s, dont 0,5 s d'écran de démarrage |
| Écran titre → toucher « Jouer » accepté | accepté à 1,44 s après l'icône (plus tôt non essayé) |
| Toucher « Jouer » → plateau du niveau 1 affiché | environ 0,3 s |
| Glisser accepté sur le plateau | commencé 1,0 s après « Jouer », pris en compte (plus tôt non essayé) |
| Touchers avant le premier geste de jeu | **1** (« Jouer »), aucun écran intermédiaire, aucun tutoriel bloquant |
| Icône → niveau 1 résolu, gestes scriptés | 3,2 s pour la pose, 5,3 s jusqu'à l'écran de victoire |
| Pose de la dernière pièce → bouton « Niveau suivant » | **environ 2,1 s** d'animation (je n'ai pas essayé de la passer en touchant) |
| Images saccadées (`gfxinfo`), niveau 2 au repos puis 4 rotations et 1 glisser | 0 sur 612, puis 0 sur 512 |
| Mémoire (PSS) sur l'écran titre | 158 Mo |
| Taille de l'APK | 9,4 Mo |

Films : `film-lancement-froid-1.jpg`, `film-lancement-froid-2-icone-a-niveau1.jpg`, `film-niveau1-pose-a-victoire.jpg`.

## Mesures par écran

Position = centre du bouton en % de la hauteur d'écran (0 % en haut). La barre de navigation du système occupe
les 48 dp du bas (5,8 % de la hauteur) sur tous les écrans, en gris clair.

| Capture | Bouton principal (dp) | Position | Plus petite cible (dp) | Plateau (% hauteur) | Plus petit texte |
|---|---|---|---|---|---|
| `01-icone-tiroir` | icône, environ 59 × 59 | sans objet | sans objet | sans objet | libellé « KevLumen » du lanceur |
| `02-ecran-demarrage` | aucun | sans objet | aucune | sans objet | aucun texte |
| `03-ecran-titre` | « Jouer » 220 × 50 | 50 % | 220 × 50 (4 boutons, 8 dp d'écart) | sans objet | sous-titre 12 sp ; pied 13 sp |
| `04-liste-niveaux` | tuile du niveau à jouer 76 × 76 | 70 % (niveau 12) | retour 48 × 48 | sans objet | compteur de chapitre 11 sp |
| `05-niveau1-depart` (5 × 5) | pièce de la réserve 68 × 68 | 87 % | boutons du haut 44 × 48 | 43 % (cases 71 dp) | « NIVEAU 1 » 11 sp ; bulle 14 sp |
| `06-niveau1-glisser-apercu-rayon` | idem | idem | idem | 43 % | idem |
| `07-niveau1-victoire` | « Niveau suivant » 220 × 50 | 60 % | 220 × 50 | masqué par le voile | « Niveau 1 · 2 coups » 14 sp |
| `08-niveau2-depart` (5 × 5) | miroirs à tourner 71 × 71 | 66 % | boutons du haut 44 × 48 | 43 % | 11 sp |
| `09-niveau3-depart` (6 × 6) | réserve 56 × 56 | 87 % | boutons du haut 44 × 48 | 43 % (cases 59 dp) | 11 sp |
| `10-niveau9-couleurs-melangees-depart` (7 × 7) | réserve 56 × 56 | 87 % | boutons du haut 44 × 48 | 43 % (cases 51 dp) | 11 sp |
| `11-indice-affiche-niveau3` | réserve 56 × 56 | 87 % | boutons du haut 44 × 48 | 43 % | 11 sp |
| `12-comment-jouer` | « Compris » 220 × 50, hors écran à l'ouverture | 87 % après défilement | retour 48 × 48 | sans objet | 14 sp |
| `13-reglages` | « Effacer la progression » 231 × 48 | 74 % | curseurs 307 × 44 | sans objet | 13 sp |

Répartition verticale du niveau 1 : barre du haut jusqu'à 11 %, bulle d'aide jusqu'à 17 %, **vide de 83 dp**,
plateau de 27 % à 72 %, **vide de 93 dp**, réserve de 83 % à 91 %, puis barre système.

## Couleurs et contrastes

Fond : nuit violette, `#07060F` à `#1E0E34` selon l'endroit. Texte principal `#EFEAFF`. Texte secondaire
`#EFEAFF` à 62 % d'opacité, rendu `#9C96B1` environ. Accent `#B9A8FF`. Or des étoiles `#FFD36B`.
Bouton principal : verre irisé translucide (rouge `#FF5F7E`, vert `#7DFFB0`, cyan `#6FD8FF` à 22–28 % d'opacité),
sans couleur pleine.

| Élément | Fond mesuré | Texte ou trait | Contraste | Seuil |
|---|---|---|---|---|
| Titre : « Jouer » sur le bouton principal | `#50888A` (rayon animé derrière) | `#EFEAFF` | **3,4:1** | 4,5 |
| Titre : « Niveaux » | `#485269` | `#EFEAFF` | 6,7:1 | 4,5 |
| Titre : « Réglages » | `#353240` | `#EFEAFF` | 10,6:1 | 4,5 |
| Titre : sous-titre 12 sp | `#120F28` | `#8D89A1` | 5,6:1 | 4,5 |
| Titre : « Casque conseillé », version | `#1D1A2A` | `#9F9BAE` | 6,3:1 | 4,5 |
| Jeu : « NIVEAU 1 » 11 sp | `#170A2D` | `#9D95B0` | 6,6:1 | 4,5 |
| Jeu : nom du niveau, bulle d'aide, icônes | `#17112D` | `#EFEAFF` | 15,5:1 | 4,5 |
| Jeu : cristal bleu éteint sur sa case | `#1A162F` | `#364D9C` | **2,3:1** | 3 |
| Jeu : cristal rouge éteint sur sa case | `#1A1631` | `#92324C` | **2,3:1** | 3 |
| Jeu : cristal vert éteint sur sa case | `#19162F` | `#319E5F` | 5,2:1 | 3 |
| Jeu : case vide sur le fond du plateau | `#19162F` | `#110D26` | **1,1:1** | 3 |
| Victoire : titre | `#0C0A19` | `#E3DEF3` | 15,0:1 | 3 |
| Victoire : « Niveau 1 · 2 coups » | `#0F0D21` | `#9995AA` | 6,6:1 | 4,5 |
| Victoire : « Niveau suivant » | `#2B4141` | `#EFEAFF` | 9,2:1 | 4,5 |
| Niveaux : compteur « 11 / 30 niveaux » | `#120E2E` | `#9C96B1` | 6,6:1 | 4,5 |
| Niveaux : titre de chapitre | `#0E0B23` | `#B7A6FC` | 9,0:1 | 4,5 |
| Niveaux : compteur de chapitre 11 sp | `#110D2C` | `#8D89A2` | 5,6:1 | 4,5 |
| Niveaux : cadenas d'une tuile verrouillée | `#141028` | `#242139` | **1,2:1** | 3 |
| Réglages : libellés | `#1A1335` | `#DBD6EC` | 12,5:1 | 4,5 |
| Réglages : textes secondaires 13 sp | `#191334` | `#9E98B2` | 6,4:1 | 4,5 |
| Barre de navigation système | `#E7E7EA` (clair) | sans objet | sans objet | sans objet |

Le contraste de « Jouer » change d'une image à l'autre : des rayons animés passent derrière les boutons.

## Défauts visibles

1. **Titre coupé** : « KevLumen » en 84 sp ne tient pas sur 384 dp et passe à la ligne après « KevLume », le « n » seul dessous.
2. **Sous-titre coupé** : « GUIDE LA LUMIÈRE JUSQU'AUX CRISTAUX » passe à la ligne, « CRISTAUX » seul.
3. **Barre de navigation claire** sur un jeu sombre, sur tous les écrans : bande gris clair de 48 dp en bas,
   le jeu n'est pas affiché bord à bord en bas.
4. **Rayons animés du titre** : ils traversent le nom du jeu, les libellés des boutons et le pied de page,
   et font tomber le contraste de « Jouer » à 3,4:1.
5. **Bouton principal peu distinct** : « Jouer » a la même taille et presque le même aspect que les trois autres,
   au milieu de l'écran (50 %) plutôt que dans la zone du pouce.
6. **Cristaux éteints peu lisibles** (rouge et bleu à 2,3:1) et **grille presque invisible** (1,1:1) :
   au départ d'un niveau, les objectifs se voient mal.
7. **Tuiles verrouillées** : cadenas à 1,2:1, quasi invisible.
8. **Pièce posée à côté sans prévenir** : la pièce tenue est dessinée 0,7 case au-dessus du doigt et c'est elle
   qui compte. En lâchant le doigt sur la case visée, la pièce se pose une case plus haut
   (`06a`, `06b` : visé ligne 5, posé ligne 4). Quand la pièce décalée tombe sur un mur, rien n'est posé et elle retourne à la réserve (vu au niveau 3).
9. **Miroir et séparateur presque identiques** dans la réserve (`10-niveau9…`) : deux barres grises, l'une à peine bleutée.
10. **Boutons du haut sans libellé** et de 44 dp de large (sous les 48 dp conseillés) ; l'icône « Indice » n'évoque pas un indice.
11. **Deux grands vides** dans l'écran de jeu (83 et 93 dp) alors que le plateau n'occupe que 43 % de la hauteur ;
    en 7 × 7 les cases tombent à 51 dp.
12. **Victoire lente** : environ 2,1 s entre la pose et le bouton « Niveau suivant ».
13. **Titre de victoire serré** : sur deux lignes, l'accent de « rétablie » touche la ligne du dessus.
14. **« Comment jouer »** : le bouton « Compris » est hors écran à l'ouverture, il faut faire défiler.
15. **Niveaux 13 et 14 ouverts** alors que le niveau 12 n'est pas fini (les chapitres suivants sont bien verrouillés) : à confirmer comme voulu.
16. **Icône absente de l'écran d'accueil** après installation par adb : elle n'est que dans le tiroir d'applications (`01-icone-tiroir`).
    Elle est détaillée et sombre, le cristal se lit mal à 59 dp à côté des icônes du top 10.
17. Pas d'écran d'accueil du joueur : ni progression, ni récompense, ni objectif du jour sur le titre ; « Continuer » remplace « Jouer » après la première partie.

Non relevé : aucun texte tronqué par des points de suspension, aucun toucher resté sans effet sur les boutons,
aucune saccade mesurée. Son et vibrations non évalués (téléphone en silencieux).

## Limites

- Niveaux 1 à 11 joués par script à partir des solutions de `spec/niveaux.json` ; le niveau 12 est capturé au départ seulement.
- L'indice a été demandé une fois, au niveau 3 (2 étoiles sur 3 pour ce niveau).
- « Effacer la progression » n'a pas été touché.
- Les seuils de réactivité (1,44 s et 1,0 s) sont les plus courts essayés, pas des minimums mesurés.
