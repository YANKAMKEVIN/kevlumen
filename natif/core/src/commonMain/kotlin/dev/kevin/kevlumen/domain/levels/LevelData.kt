package dev.kevin.kevlumen.domain.levels

import dev.kevin.kevlumen.domain.model.Chapter
import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.PieceKind

// Fichier écrit par natif/outils/niveaux-kotlin.ts (npm run natif:niveaux) depuis src/engine/levels.ts : ne pas modifier à la main.

/** Les 30 niveaux du jeu web, dans l'ordre. */
internal val LEVEL_DATA: List<Level> =
    listOf(
        Level(
            w = 5,
            h = 5,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 4, 0, c = 4),
                    cell(PieceKind.SRC, 2, 4, c = 4, d = 0),
                ),
            tray = listOf(piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(4, 4, PieceKind.MIR, 0),
                ),
            solRot = listOf(),
            name = "Première lueur",
            hint = "Fais glisser le miroir depuis le bas et pose-le sur le rayon pour guider la lumière jusqu’au cristal.",
        ),
        Level(
            w = 5,
            h = 5,
            cells =
                listOf(
                    cell(PieceKind.WALL, 2, 0),
                    cell(PieceKind.SRC, 4, 1, c = 1, d = 1),
                    cell(PieceKind.CRYS, 0, 2, c = 1),
                    cell(PieceKind.MIR, 0, 4, o = 0, rot = true),
                    cell(PieceKind.MIR, 4, 4, o = 1, rot = true),
                ),
            tray = listOf(),
            sol =
                listOf(),
            solRot = listOf(turn(4, 4, 0), turn(0, 4, 1)),
            name = "Pivot",
            hint = "Touche un miroir posé pour le faire pivoter.",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.SRC, 0, 0, c = 2, d = 1),
                    cell(PieceKind.WALL, 1, 0),
                    cell(PieceKind.WALL, 0, 3),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.CRYS, 5, 5, c = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(0, 2, PieceKind.MIR, 1),
                    step(5, 2, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Double reflet",
            hint = "Deux miroirs, un seul chemin.",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.MIR, 1, 0, o = 1, rot = true),
                    cell(PieceKind.WALL, 0, 1),
                    cell(PieceKind.CRYS, 1, 1, c = 7),
                    cell(PieceKind.WALL, 4, 1),
                    cell(PieceKind.WALL, 2, 4),
                    cell(PieceKind.WALL, 3, 4),
                    cell(PieceKind.SRC, 3, 5, c = 7, d = 0),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(5, 5, PieceKind.MIR, 0),
                    step(5, 0, PieceKind.MIR, 1),
                ),
            solRot = listOf(turn(1, 0, 0)),
            name = "Lumière blanche",
            hint = "Les cristaux ne s’allument qu’avec leur couleur exacte.",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 3, 0, c = 5),
                    cell(PieceKind.SRC, 2, 1, c = 4, d = 0),
                    cell(PieceKind.WALL, 4, 3),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.SRC, 3, 5, c = 1, d = 3),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(5, 1, PieceKind.MIR, 0),
                    step(5, 0, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Magenta",
            hint = "Les lumières s’additionnent : rouge + bleu = magenta.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.SRC, 0, 1, c = 1, d = 1),
                    cell(PieceKind.WALL, 1, 2),
                    cell(PieceKind.CRYS, 2, 4, c = 3),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.WALL, 3, 5),
                    cell(PieceKind.WALL, 3, 6),
                    cell(PieceKind.SRC, 6, 6, c = 2, d = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(0, 4, PieceKind.MIR, 1),
                    step(4, 4, PieceKind.MIR, 1),
                    step(4, 6, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Aube jaune",
            hint = "Rouge + vert = jaune. Un cristal peut recevoir plusieurs rayons.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 1, 0, c = 3),
                    cell(PieceKind.MIR, 2, 0, o = 1, rot = true),
                    cell(PieceKind.MIR, 5, 0, o = 0, rot = true),
                    cell(PieceKind.SRC, 0, 2, c = 2, d = 3),
                    cell(PieceKind.WALL, 4, 3),
                    cell(PieceKind.SRC, 2, 4, c = 4, d = 3),
                    cell(PieceKind.WALL, 3, 4),
                    cell(PieceKind.SRC, 0, 5, c = 1, d = 0),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.CRYS, 5, 5, c = 4),
                    cell(PieceKind.WALL, 6, 5),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(1, 5, PieceKind.MIR, 0),
                    step(0, 0, PieceKind.MIR, 0),
                ),
            solRot = listOf(turn(2, 0, 0), turn(5, 0, 1)),
            name = "Trois sources",
            hint = "Rouge, vert et bleu ensemble donnent du blanc.",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 5, 0, c = 6),
                    cell(PieceKind.WALL, 1, 1),
                    cell(PieceKind.CRYS, 2, 1, c = 6),
                    cell(PieceKind.SRC, 2, 3, c = 6, d = 0),
                    cell(PieceKind.WALL, 4, 5),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(5, 3, PieceKind.MIR, 0),
                    step(5, 1, PieceKind.SPL, 1),
                ),
            solRot = listOf(),
            name = "Le séparateur",
            hint = "Le séparateur laisse passer la lumière ET la reflète en même temps.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 1, 0, c = 1),
                    cell(PieceKind.SRC, 5, 0, c = 1, d = 1),
                    cell(PieceKind.CRYS, 0, 2, c = 4),
                    cell(PieceKind.CRYS, 6, 2, c = 1),
                    cell(PieceKind.WALL, 4, 3),
                    cell(PieceKind.WALL, 1, 4),
                    cell(PieceKind.WALL, 3, 4),
                    cell(PieceKind.SRC, 5, 5, c = 4, d = 3),
                    cell(PieceKind.WALL, 1, 6),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(5, 1, PieceKind.SPL, 0),
                    step(1, 1, PieceKind.MIR, 1),
                    step(5, 2, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Fourche",
            hint = "Un rayon, deux destins.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.WALL, 0, 0),
                    cell(PieceKind.WALL, 5, 0),
                    cell(PieceKind.WALL, 4, 1),
                    cell(PieceKind.CRYS, 0, 2, c = 7),
                    cell(PieceKind.WALL, 5, 2),
                    cell(PieceKind.WALL, 2, 4),
                    cell(PieceKind.CRYS, 0, 5, c = 7),
                    cell(PieceKind.SRC, 4, 5, c = 7, d = 3),
                    cell(PieceKind.CRYS, 5, 6, c = 7),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(4, 2, PieceKind.MIR, 1),
                    step(1, 2, PieceKind.SPL, 0),
                    step(1, 5, PieceKind.SPL, 0),
                    step(1, 6, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Éventail",
            hint = "",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.SRC, 0, 0, c = 5, d = 1),
                    cell(PieceKind.WALL, 2, 0),
                    cell(PieceKind.CRYS, 3, 0, c = 5),
                    cell(PieceKind.WALL, 3, 1),
                    cell(PieceKind.WALL, 5, 1),
                    cell(PieceKind.MIR, 4, 3, o = 1, rot = true),
                    cell(PieceKind.WALL, 1, 5),
                    cell(PieceKind.CRYS, 2, 5, c = 5),
                    cell(PieceKind.WALL, 0, 6),
                    cell(PieceKind.CRYS, 1, 6, c = 2),
                    cell(PieceKind.SRC, 4, 6, c = 2, d = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(0, 3, PieceKind.MIR, 1),
                    step(4, 0, PieceKind.MIR, 1),
                    step(2, 3, PieceKind.SPL, 1),
                ),
            solRot = listOf(turn(4, 3, 0)),
            name = "Ricochets",
            hint = "",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 4, 0, c = 1),
                    cell(PieceKind.WALL, 2, 1),
                    cell(PieceKind.SRC, 0, 2, c = 7, d = 0),
                    cell(PieceKind.WALL, 5, 4),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.FLT, c = 1)),
            sol =
                listOf(
                    step(4, 2, PieceKind.MIR, 0),
                    step(4, 1, PieceKind.FLT, 0, c = 1),
                ),
            solRot = listOf(),
            name = "Le filtre",
            hint = "Un filtre ne laisse passer que sa propre couleur.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.WALL, 0, 2),
                    cell(PieceKind.WALL, 4, 2),
                    cell(PieceKind.CRYS, 4, 3, c = 7),
                    cell(PieceKind.SRC, 0, 4, c = 7, d = 0),
                    cell(PieceKind.WALL, 3, 5),
                    cell(PieceKind.WALL, 2, 6),
                    cell(PieceKind.CRYS, 6, 6, c = 3),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.FLT, c = 3)),
            sol =
                listOf(
                    step(6, 4, PieceKind.MIR, 1),
                    step(5, 4, PieceKind.FLT, 0, c = 3),
                    step(4, 4, PieceKind.SPL, 0),
                ),
            solRot = listOf(),
            name = "Verre ambré",
            hint = "",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.WALL, 1, 0),
                    cell(PieceKind.SRC, 5, 0, c = 7, d = 1),
                    cell(PieceKind.WALL, 1, 2),
                    cell(PieceKind.WALL, 4, 2),
                    cell(PieceKind.CRYS, 4, 3, c = 4),
                    cell(PieceKind.WALL, 0, 5),
                    cell(PieceKind.CRYS, 1, 5, c = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.FLT, c = 2), piece(PieceKind.FLT, c = 4)),
            sol =
                listOf(
                    step(5, 5, PieceKind.MIR, 0),
                    step(4, 5, PieceKind.SPL, 1),
                    step(2, 5, PieceKind.FLT, 0, c = 2),
                    step(4, 4, PieceKind.FLT, 0, c = 4),
                ),
            solRot = listOf(),
            name = "Tamis",
            hint = "",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.SRC, 4, 0, c = 7, d = 1),
                    cell(PieceKind.WALL, 5, 0),
                    cell(PieceKind.WALL, 2, 2),
                    cell(PieceKind.CRYS, 0, 4, c = 4),
                    cell(PieceKind.CRYS, 6, 4, c = 1),
                    cell(PieceKind.CRYS, 4, 6, c = 2),
                ),
            tray = listOf(piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(4, 4, PieceKind.PRI, 1),
                ),
            solRot = listOf(),
            name = "Le prisme",
            hint = "Le prisme décompose la lumière blanche en rouge, vert et bleu. Oriente-le face au rayon.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 3, 0, c = 4),
                    cell(PieceKind.SRC, 6, 0, c = 7, d = 1),
                    cell(PieceKind.CRYS, 0, 2, c = 2),
                    cell(PieceKind.WALL, 1, 3),
                    cell(PieceKind.CRYS, 0, 4, c = 1),
                    cell(PieceKind.WALL, 6, 4),
                    cell(PieceKind.WALL, 1, 5),
                    cell(PieceKind.WALL, 2, 5),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(6, 2, PieceKind.MIR, 0),
                    step(3, 2, PieceKind.PRI, 2),
                    step(3, 4, PieceKind.MIR, 0),
                ),
            solRot = listOf(),
            name = "Arc-en-ciel",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 4, 0, c = 4),
                    cell(PieceKind.WALL, 7, 0),
                    cell(PieceKind.WALL, 2, 3),
                    cell(PieceKind.WALL, 5, 3),
                    cell(PieceKind.WALL, 3, 5),
                    cell(PieceKind.WALL, 1, 6),
                    cell(PieceKind.WALL, 2, 6),
                    cell(PieceKind.CRYS, 3, 6, c = 1),
                    cell(PieceKind.SRC, 7, 6, c = 7, d = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.PRI), piece(PieceKind.FLT, c = 5)),
            sol =
                listOf(
                    step(4, 6, PieceKind.PRI, 2),
                    step(4, 7, PieceKind.MIR, 0),
                    step(6, 6, PieceKind.FLT, 0, c = 5),
                    step(3, 7, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Spectre",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 0, 0, c = 1),
                    cell(PieceKind.WALL, 1, 0),
                    cell(PieceKind.SRC, 5, 0, c = 7, d = 1),
                    cell(PieceKind.SRC, 6, 0, c = 1, d = 1),
                    cell(PieceKind.CRYS, 7, 1, c = 4),
                    cell(PieceKind.WALL, 0, 2),
                    cell(PieceKind.WALL, 3, 2),
                    cell(PieceKind.WALL, 3, 3),
                    cell(PieceKind.WALL, 4, 3),
                    cell(PieceKind.WALL, 5, 6),
                    cell(PieceKind.CRYS, 6, 7, c = 1),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(5, 2, PieceKind.MIR, 0),
                    step(4, 2, PieceKind.MIR, 1),
                    step(4, 1, PieceKind.PRI, 3),
                    step(0, 1, PieceKind.SPL, 1),
                ),
            solRot = listOf(),
            name = "Réfraction",
            hint = "",
        ),
        Level(
            w = 6,
            h = 6,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 3, 0, c = 5),
                    cell(PieceKind.WALL, 5, 1),
                    cell(PieceKind.SRC, 0, 2, c = 5, d = 1),
                    cell(PieceKind.DARK, 4, 4),
                    cell(PieceKind.WALL, 0, 5),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR)),
            sol =
                listOf(
                    step(0, 4, PieceKind.MIR, 1),
                    step(3, 4, PieceKind.MIR, 0),
                ),
            solRot = listOf(),
            name = "Cristal d’ombre",
            hint = "Les cristaux d’ombre doivent rester dans le noir.",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 0, 0, c = 7),
                    cell(PieceKind.SRC, 1, 0, c = 7, d = 1),
                    cell(PieceKind.WALL, 2, 0),
                    cell(PieceKind.WALL, 3, 0),
                    cell(PieceKind.WALL, 5, 2),
                    cell(PieceKind.DARK, 0, 3),
                    cell(PieceKind.CRYS, 6, 3, c = 7),
                    cell(PieceKind.WALL, 1, 4),
                    cell(PieceKind.DARK, 5, 4),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(1, 2, PieceKind.SPL, 0),
                    step(0, 2, PieceKind.MIR, 1),
                    step(1, 3, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Pénombre",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.SRC, 0, 1, c = 7, d = 1),
                    cell(PieceKind.WALL, 4, 2),
                    cell(PieceKind.WALL, 3, 3),
                    cell(PieceKind.WALL, 2, 4),
                    cell(PieceKind.CRYS, 3, 5, c = 1),
                    cell(PieceKind.WALL, 7, 5),
                    cell(PieceKind.DARK, 0, 7),
                    cell(PieceKind.DARK, 1, 7),
                    cell(PieceKind.WALL, 4, 7),
                    cell(PieceKind.CRYS, 7, 7, c = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(0, 6, PieceKind.MIR, 1),
                    step(7, 6, PieceKind.MIR, 1),
                    step(3, 6, PieceKind.PRI, 0),
                ),
            solRot = listOf(),
            name = "Éclipse",
            hint = "",
        ),
        Level(
            w = 7,
            h = 7,
            cells =
                listOf(
                    cell(PieceKind.SRC, 1, 0, c = 4, d = 1),
                    cell(PieceKind.CRYS, 2, 1, c = 4),
                    cell(PieceKind.WALL, 3, 1),
                    cell(PieceKind.WALL, 5, 1),
                    cell(PieceKind.WALL, 6, 3),
                    cell(PieceKind.WALL, 4, 4),
                    cell(PieceKind.CRYS, 0, 5, c = 3),
                    cell(PieceKind.SRC, 1, 6, c = 3, d = 3),
                    cell(PieceKind.WALL, 5, 6),
                    cell(PieceKind.CRYS, 6, 6, c = 4),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.FLT, c = 2)),
            sol =
                listOf(
                    step(1, 1, PieceKind.SPL, 1),
                    step(1, 5, PieceKind.MIR, 1),
                    step(6, 5, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Leurre",
            hint = "Toutes les pièces ne sont pas forcément utiles…",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.SRC, 3, 0, c = 7, d = 0),
                    cell(PieceKind.CRYS, 7, 0, c = 7),
                    cell(PieceKind.WALL, 0, 1),
                    cell(PieceKind.CRYS, 3, 1, c = 1),
                    cell(PieceKind.WALL, 4, 1),
                    cell(PieceKind.WALL, 4, 2),
                    cell(PieceKind.MIR, 6, 3, o = 1, rot = true),
                    cell(PieceKind.WALL, 0, 6),
                    cell(PieceKind.WALL, 5, 6),
                    cell(PieceKind.CRYS, 3, 7, c = 4),
                    cell(PieceKind.WALL, 7, 7),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(6, 0, PieceKind.SPL, 1),
                    step(0, 3, PieceKind.MIR, 1),
                    step(0, 2, PieceKind.MIR, 0),
                    step(3, 2, PieceKind.PRI, 0),
                ),
            solRot = listOf(turn(6, 3, 0)),
            name = "Kaléidoscope",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.WALL, 3, 0),
                    cell(PieceKind.WALL, 3, 2),
                    cell(PieceKind.SRC, 0, 3, c = 7, d = 0),
                    cell(PieceKind.CRYS, 7, 4, c = 1),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.WALL, 7, 5),
                    cell(PieceKind.WALL, 1, 6),
                    cell(PieceKind.DARK, 2, 6),
                    cell(PieceKind.SRC, 7, 6, c = 7, d = 2),
                    cell(PieceKind.WALL, 2, 7),
                    cell(PieceKind.CRYS, 5, 7, c = 6),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.FLT, c = 1), piece(PieceKind.FLT, c = 6)),
            sol =
                listOf(
                    step(5, 6, PieceKind.MIR, 0),
                    step(2, 3, PieceKind.FLT, 0, c = 1),
                    step(7, 3, PieceKind.MIR, 1),
                    step(6, 6, PieceKind.FLT, 0, c = 6),
                ),
            solRot = listOf(),
            name = "Vitrail",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 4, 0, c = 4),
                    cell(PieceKind.WALL, 5, 0),
                    cell(PieceKind.SRC, 6, 0, c = 1, d = 1),
                    cell(PieceKind.SRC, 1, 1, c = 2, d = 0),
                    cell(PieceKind.DARK, 7, 1),
                    cell(PieceKind.WALL, 1, 2),
                    cell(PieceKind.WALL, 5, 3),
                    cell(PieceKind.CRYS, 7, 4, c = 1),
                    cell(PieceKind.WALL, 2, 5),
                    cell(PieceKind.SRC, 4, 5, c = 4, d = 3),
                    cell(PieceKind.WALL, 7, 5),
                    cell(PieceKind.WALL, 1, 7),
                    cell(PieceKind.WALL, 2, 7),
                    cell(PieceKind.CRYS, 3, 7, c = 4),
                    cell(PieceKind.CRYS, 6, 7, c = 4),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.SPL)),
            sol =
                listOf(
                    step(4, 1, PieceKind.SPL, 1),
                    step(4, 4, PieceKind.SPL, 0),
                    step(6, 4, PieceKind.MIR, 1),
                    step(3, 1, PieceKind.MIR, 0),
                ),
            solRot = listOf(),
            name = "Nébuleuse",
            hint = "",
        ),
        Level(
            w = 8,
            h = 8,
            cells =
                listOf(
                    cell(PieceKind.WALL, 1, 0),
                    cell(PieceKind.SRC, 7, 1, c = 7, d = 1),
                    cell(PieceKind.WALL, 2, 2),
                    cell(PieceKind.WALL, 3, 2),
                    cell(PieceKind.WALL, 2, 4),
                    cell(PieceKind.CRYS, 0, 5, c = 3),
                    cell(PieceKind.WALL, 3, 6),
                    cell(PieceKind.WALL, 4, 7),
                    cell(PieceKind.CRYS, 5, 7, c = 2),
                    cell(PieceKind.CRYS, 6, 7, c = 1),
                    cell(PieceKind.DARK, 7, 7),
                ),
            tray =
                listOf(
                    piece(PieceKind.MIR),
                    piece(PieceKind.MIR),
                    piece(PieceKind.SPL),
                    piece(PieceKind.PRI),
                    piece(PieceKind.FLT, c = 3),
                ),
            sol =
                listOf(
                    step(7, 6, PieceKind.MIR, 0),
                    step(5, 6, PieceKind.MIR, 0),
                    step(6, 6, PieceKind.PRI, 2),
                    step(7, 2, PieceKind.FLT, 0, c = 3),
                    step(7, 5, PieceKind.SPL, 0),
                ),
            solRot = listOf(),
            name = "Constellation",
            hint = "",
        ),
        Level(
            w = 9,
            h = 9,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 1, 0, c = 2),
                    cell(PieceKind.DARK, 0, 1),
                    cell(PieceKind.SRC, 8, 1, c = 7, d = 2),
                    cell(PieceKind.MIR, 3, 3, o = 0, rot = true),
                    cell(PieceKind.WALL, 1, 4),
                    cell(PieceKind.WALL, 5, 4),
                    cell(PieceKind.CRYS, 2, 5, c = 4),
                    cell(PieceKind.WALL, 4, 5),
                    cell(PieceKind.WALL, 2, 6),
                    cell(PieceKind.WALL, 5, 6),
                    cell(PieceKind.WALL, 8, 7),
                    cell(PieceKind.CRYS, 0, 8, c = 1),
                    cell(PieceKind.WALL, 1, 8),
                    cell(PieceKind.WALL, 2, 8),
                    cell(PieceKind.SRC, 5, 8, c = 4, d = 2),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(3, 8, PieceKind.MIR, 1),
                    step(1, 1, PieceKind.MIR, 1),
                    step(0, 3, PieceKind.SPL, 0),
                    step(2, 3, PieceKind.MIR, 0),
                    step(2, 1, PieceKind.PRI, 2),
                ),
            solRot = listOf(turn(3, 3, 1)),
            name = "Aurore",
            hint = "",
        ),
        Level(
            w = 9,
            h = 9,
            cells =
                listOf(
                    cell(PieceKind.WALL, 1, 0),
                    cell(PieceKind.WALL, 7, 0),
                    cell(PieceKind.WALL, 8, 0),
                    cell(PieceKind.DARK, 0, 1),
                    cell(PieceKind.DARK, 1, 1),
                    cell(PieceKind.SRC, 8, 1, c = 7, d = 2),
                    cell(PieceKind.CRYS, 0, 3, c = 7),
                    cell(PieceKind.WALL, 5, 3),
                    cell(PieceKind.WALL, 8, 4),
                    cell(PieceKind.WALL, 4, 5),
                    cell(PieceKind.WALL, 5, 5),
                    cell(PieceKind.CRYS, 0, 6, c = 4),
                    cell(PieceKind.CRYS, 4, 6, c = 1),
                    cell(PieceKind.CRYS, 0, 7, c = 2),
                    cell(PieceKind.CRYS, 3, 7, c = 1),
                    cell(PieceKind.WALL, 6, 7),
                    cell(PieceKind.WALL, 1, 8),
                    cell(PieceKind.WALL, 3, 8),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.SPL), piece(PieceKind.SPL), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(2, 1, PieceKind.MIR, 0),
                    step(2, 7, PieceKind.MIR, 0),
                    step(2, 3, PieceKind.SPL, 0),
                    step(2, 6, PieceKind.PRI, 1),
                    step(3, 6, PieceKind.SPL, 1),
                ),
            solRot = listOf(),
            name = "Labyrinthe de verre",
            hint = "",
        ),
        Level(
            w = 9,
            h = 9,
            cells =
                listOf(
                    cell(PieceKind.SRC, 0, 0, c = 7, d = 0),
                    cell(PieceKind.WALL, 0, 1),
                    cell(PieceKind.CRYS, 8, 1, c = 2),
                    cell(PieceKind.WALL, 1, 2),
                    cell(PieceKind.WALL, 4, 2),
                    cell(PieceKind.WALL, 8, 2),
                    cell(PieceKind.WALL, 1, 3),
                    cell(PieceKind.WALL, 6, 3),
                    cell(PieceKind.WALL, 8, 3),
                    cell(PieceKind.WALL, 3, 5),
                    cell(PieceKind.CRYS, 6, 5, c = 4),
                    cell(PieceKind.CRYS, 3, 6, c = 6),
                    cell(PieceKind.DARK, 2, 7),
                    cell(PieceKind.SRC, 8, 7, c = 7, d = 2),
                    cell(PieceKind.WALL, 2, 8),
                    cell(PieceKind.CRYS, 6, 8, c = 1),
                ),
            tray = listOf(piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.MIR), piece(PieceKind.PRI), piece(PieceKind.PRI)),
            sol =
                listOf(
                    step(3, 7, PieceKind.MIR, 1),
                    step(6, 7, PieceKind.PRI, 2),
                    step(2, 0, PieceKind.PRI, 0),
                    step(8, 0, PieceKind.MIR, 1),
                    step(2, 6, PieceKind.MIR, 1),
                ),
            solRot = listOf(),
            name = "Supernova",
            hint = "",
        ),
        Level(
            w = 9,
            h = 9,
            cells =
                listOf(
                    cell(PieceKind.CRYS, 4, 0, c = 4),
                    cell(PieceKind.WALL, 7, 0),
                    cell(PieceKind.WALL, 0, 1),
                    cell(PieceKind.CRYS, 7, 1, c = 1),
                    cell(PieceKind.WALL, 1, 2),
                    cell(PieceKind.WALL, 2, 2),
                    cell(PieceKind.WALL, 6, 2),
                    cell(PieceKind.SRC, 1, 3, c = 1, d = 1),
                    cell(PieceKind.CRYS, 8, 3, c = 2),
                    cell(PieceKind.WALL, 0, 4),
                    cell(PieceKind.WALL, 3, 4),
                    cell(PieceKind.WALL, 8, 4),
                    cell(PieceKind.SRC, 5, 5, c = 7, d = 0),
                    cell(PieceKind.MIR, 7, 5, o = 1, rot = true),
                    cell(PieceKind.DARK, 7, 6),
                    cell(PieceKind.WALL, 3, 7),
                    cell(PieceKind.DARK, 7, 7),
                    cell(PieceKind.CRYS, 1, 8, c = 1),
                ),
            tray =
                listOf(
                    piece(PieceKind.MIR),
                    piece(PieceKind.MIR),
                    piece(PieceKind.MIR),
                    piece(PieceKind.MIR),
                    piece(PieceKind.SPL),
                    piece(PieceKind.PRI),
                    piece(PieceKind.FLT, c = 4),
                ),
            sol =
                listOf(
                    step(7, 4, PieceKind.MIR, 1),
                    step(6, 4, PieceKind.SPL, 1),
                    step(4, 4, PieceKind.MIR, 1),
                    step(6, 3, PieceKind.MIR, 0),
                    step(7, 3, PieceKind.PRI, 0),
                    step(5, 4, PieceKind.FLT, 0, c = 4),
                ),
            solRot = listOf(turn(7, 5, 0)),
            name = "Lumière éternelle",
            hint = "Le dernier cristal. Tout ce que tu as appris.",
        ),
    )

/** Les 6 chapitres : nom, premier niveau, fin exclue. */
internal val CHAPTER_DATA: List<Chapter> =
    listOf(
        Chapter("Reflets", 0, 7),
        Chapter("Séparateurs", 7, 11),
        Chapter("Filtres", 11, 14),
        Chapter("Prismes", 14, 18),
        Chapter("Ombres", 18, 22),
        Chapter("Aurore", 22, 30),
    )
