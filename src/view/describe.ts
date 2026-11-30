/** Descriptions en mots du plateau, pour le jeu au clavier et les lecteurs d'écran. Sans DOM. */
import type { Cell, Trace } from '../engine/types';

const MASC = ['', 'rouge', 'vert', 'jaune', 'bleu', 'magenta', 'cyan', 'blanc'];
const FEM = ['', 'rouge', 'verte', 'jaune', 'bleue', 'magenta', 'cyan', 'blanche'];
/** D'où vient la lumière qu'accepte un prisme d'orientation o (direction du rayon entrant). */
const FROM = ['de la gauche', 'du haut', 'de la droite', 'du bas'];
const TOWARD = ['vers la droite', 'vers le bas', 'vers la gauche', 'vers le haut'];

/** Nom d'une sorte de pièce (avec sa couleur). */
export function pieceName(t: string, c?: number): string {
  const col = c ?? 7;
  switch (t) {
    case 'src': return `source ${FEM[col]}`;
    case 'crys': return `cristal ${MASC[col]}`;
    case 'dark': return 'cristal d’ombre';
    case 'wall': return 'mur';
    case 'mir': return 'miroir';
    case 'spl': return 'séparateur';
    case 'pri': return 'prisme';
    case 'flt': return `filtre ${MASC[col]}`;
    default: return 'pièce';
  }
}

/** Orientation lisible d'une pièce, ou '' si elle n'en a pas. */
export function orientationText(g: Cell): string {
  if (g.t === 'mir' || g.t === 'spl') return g.o ? 'penché comme \\' : 'penché comme /';
  if (g.t === 'pri') return `reçoit la lumière ${FROM[g.o ?? 0]}`;
  if (g.t === 'src') return `éclaire ${TOWARD[g.d ?? 0]}`;
  return '';
}

/** Position lisible de la case i (colonnes et lignes comptées depuis 1). */
export function cellPos(i: number, w: number): string {
  return `colonne ${(i % w) + 1}, ligne ${((i / w) | 0) + 1}`;
}

/** Description complète d'une case : position, pièce, orientation, état d'un cristal. */
export function describeCell(g: Cell | null, i: number, w: number, tr: Trace | null): string {
  const pos = cellPos(i, w);
  if (!g) return `${pos} : case vide`;
  const parts = [pieceName(g.t, g.c)];
  const or = orientationText(g);
  if (or) parts.push(or);
  if (g.t === 'crys') parts.push(tr && tr.hits.get(i) === g.c ? 'allumé' : 'éteint');
  if (g.t === 'dark') parts.push(tr && tr.hits.get(i) ? 'éclairé, il doit rester dans le noir' : 'dans le noir');
  if (g.fixed && g.rot) parts.push('fixe, peut tourner');
  else if (!g.fixed && g.t !== 'wall') parts.push('mobile');
  return `${pos} : ${parts.join(', ')}`;
}

/** Case visée après un déplacement (dx, dy) du curseur, bloquée aux bords du plateau. */
export function moveCursor(cell: number, w: number, h: number, dx: number, dy: number): number {
  if (cell < 0) return ((h / 2) | 0) * w + ((w / 2) | 0);
  const x = Math.max(0, Math.min(w - 1, (cell % w) + dx));
  const y = Math.max(0, Math.min(h - 1, ((cell / w) | 0) + dy));
  return y * w + x;
}
