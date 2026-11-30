/**
 * Écrit les 30 niveaux et les 6 chapitres du jeu web en Kotlin (core/.../domain/levels/LevelData.kt).
 * Les données restent celles du jeu web : un test de conformité (LevelsConformanceTest) les compare
 * à natif/spec/niveaux.json, et la CI web vérifie que ce fichier est à jour.
 *
 *   npm run natif:niveaux (écrit par ecrire-niveaux.ts)
 */
import { CHAPTERS, LEVELS } from '../../src/engine/levels';
import type { Level } from '../../src/engine/types';

const KIND: Record<string, string> = {
  src: 'SRC', crys: 'CRYS', dark: 'DARK', wall: 'WALL', mir: 'MIR', spl: 'SPL', pri: 'PRI', flt: 'FLT',
};

const str = (s: string): string => JSON.stringify(s).replace(/\$/g, '\\$');
const opt = (name: string, v: number | undefined): string => (v === undefined ? '' : `, ${name} = ${v}`);

/** Longueur de ligne maximale de ktlint (natif/.editorconfig). */
const MAX_LINE = 140;

function level(L: Level): string {
  const lines: string[] = [];
  lines.push('        Level(');
  lines.push(`            w = ${L.w},`);
  lines.push(`            h = ${L.h},`);
  lines.push('            cells =');
  lines.push('                listOf(');
  for (const c of L.cells) {
    lines.push(`                    cell(PieceKind.${KIND[c.t]}, ${c.x}, ${c.y}${opt('o', c.o)}${opt('c', c.c)}${opt('d', c.d)}${c.rot ? ', rot = true' : ''}),`);
  }
  lines.push('                ),');
  const tray = L.tray.map(p => `piece(PieceKind.${KIND[p.t]}${opt('c', p.c)})`);
  const oneLine = `            tray = listOf(${tray.join(', ')}),`;
  if (oneLine.length <= MAX_LINE) {
    lines.push(oneLine);
  } else {
    // Même mise en forme que ktlint au-delà de 140 colonnes.
    lines.push('            tray =', '                listOf(', ...tray.map(t => `                    ${t},`), '                ),');
  }
  lines.push('            sol =');
  if (L.sol.length === 0) {
    lines.push('                listOf(),');
  } else {
    lines.push('                listOf(');
    for (const s of L.sol) lines.push(`                    step(${s.x}, ${s.y}, PieceKind.${KIND[s.t ?? '']}, ${s.o ?? 0}${opt('c', s.c)}),`);
    lines.push('                ),');
  }
  lines.push(`            solRot = listOf(${(L.solRot ?? []).map(s => `turn(${s.x}, ${s.y}, ${s.o})`).join(', ')}),`);
  lines.push(`            name = ${str(L.name)},`);
  lines.push(`            hint = ${str(L.hint)},`);
  lines.push('        ),');
  return lines.join('\n');
}

/** Contenu de LevelData.kt. */
export const levelDataKotlin = (): string => `package dev.kevin.kevlumen.domain.levels

import dev.kevin.kevlumen.domain.model.Chapter
import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.PieceKind

// Fichier écrit par natif/outils/niveaux-kotlin.ts (npm run natif:niveaux) depuis src/engine/levels.ts : ne pas modifier à la main.

/** Les 30 niveaux du jeu web, dans l'ordre. */
internal val LEVEL_DATA: List<Level> =
    listOf(
${LEVELS.map(level).join('\n')}
    )

/** Les 6 chapitres : nom, premier niveau, fin exclue. */
internal val CHAPTER_DATA: List<Chapter> =
    listOf(
${CHAPTERS.map(([n, a, b]) => `        Chapter(${str(n)}, ${a}, ${b}),`).join('\n')}
    )
`;

export const LEVEL_DATA_FILE = new URL('../core/src/commonMain/kotlin/dev/kevin/kevlumen/domain/levels/LevelData.kt', import.meta.url);
