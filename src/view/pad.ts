/**
 * Manette : lecture des boutons (disposition « standard » des navigateurs) et choix du bouton
 * voisin dans un écran. Sans DOM, testé sous Node ; branché par app/manette.ts.
 *
 * Croix ou stick gauche : viser (répété si on le garde), A : valider, B : retour, X : reprendre la
 * pièce, Y : indice, LB / RB : pièce précédente / suivante de la réserve, Select : annuler,
 * Start : liste des niveaux.
 */

export type PadAction =
  | 'up' | 'down' | 'left' | 'right'
  | 'ok' | 'back' | 'remove' | 'hint' | 'prev' | 'next' | 'undo' | 'menu';

/** Boutons de la disposition standard → action (les directions sont lues à part). */
const BOUTONS: readonly (readonly [number, PadAction])[] = [
  [0, 'ok'], [1, 'back'], [2, 'remove'], [3, 'hint'], [4, 'prev'], [5, 'next'], [8, 'undo'], [9, 'menu'],
];
const DIRS: readonly PadAction[] = ['up', 'down', 'left', 'right'];
/** Croix : haut, bas, gauche, droite. */
const CROIX = [12, 13, 14, 15];

/** Seuil du stick (en deçà : position de repos). */
export const STICK_SEUIL = 0.5;
/** Une direction gardée se répète après ce délai (s)… */
export const REPET_DELAI = 0.4;
/** … puis à ce rythme (s). */
export const REPET_PAS = 0.13;

export interface PadButton { readonly pressed: boolean }

/** Direction tenue (0 haut, 1 bas, 2 gauche, 3 droite, -1 aucune) d'après la croix puis le stick. */
export function directionTenue(b: ArrayLike<PadButton | undefined>, axes: ArrayLike<number>): number {
  for (let k = 0; k < 4; k++) if (b[CROIX[k]]?.pressed) return k;
  const x = axes[0] ?? 0, y = axes[1] ?? 0;
  if (Math.max(Math.abs(x), Math.abs(y)) < STICK_SEUIL) return -1;
  if (Math.abs(x) > Math.abs(y)) return x > 0 ? 3 : 2;
  return y > 0 ? 1 : 0;
}

/**
 * Transforme l'état d'une manette, lu à chaque image, en actions : un bouton agit à l'appui
 * (jamais tant qu'on le garde), une direction agit à l'appui puis se répète. Un bouton déjà
 * enfoncé au branchement n'agit qu'après avoir été relâché. Aucune allocation par image : les
 * actions sont écrites dans le tableau fourni.
 */
export class PadReader {
  private prev: boolean[] = [];
  private dir = -1;
  private next = 0;
  private armed = false;

  /** Oublie l'état (manette débranchée) : ce qui reste enfoncé est ignoré jusqu'au relâchement. */
  reset(): void { this.armed = false; this.dir = -1; this.prev.length = 0; }

  lire(b: ArrayLike<PadButton | undefined>, axes: ArrayLike<number>, t: number, out: PadAction[]): void {
    out.length = 0;
    const d = directionTenue(b, axes);
    if (!this.armed) {
      for (const [i] of BOUTONS) this.prev[i] = !!b[i]?.pressed;
      this.dir = d; this.next = t + REPET_DELAI;
      this.armed = true;
      return;
    }
    for (const [i, a] of BOUTONS) {
      const on = !!b[i]?.pressed;
      if (on && !this.prev[i]) out.push(a);
      this.prev[i] = on;
    }
    if (d !== this.dir) {
      this.dir = d;
      if (d >= 0) { out.push(DIRS[d]); this.next = t + REPET_DELAI; }
    } else if (d >= 0 && t >= this.next) {
      out.push(DIRS[d]); this.next = t + REPET_PAS;
    }
  }
}

export interface Centre { readonly x: number; readonly y: number }

/**
 * Élément voisin dans une direction (pour se déplacer entre les boutons d'un écran) : le plus
 * proche dont le centre est bien de ce côté, l'écart de travers comptant double. -1 s'il n'y en a pas.
 */
export function voisin(c: readonly Centre[], from: number, dir: 'up' | 'down' | 'left' | 'right'): number {
  const o = c[from];
  if (!o) return c.length ? 0 : -1;
  let best = -1, bestScore = Infinity;
  for (let i = 0; i < c.length; i++) {
    if (i === from) continue;
    const dx = c[i].x - o.x, dy = c[i].y - o.y;
    const along = dir === 'left' ? -dx : dir === 'right' ? dx : dir === 'up' ? -dy : dy;
    const across = dir === 'left' || dir === 'right' ? Math.abs(dy) : Math.abs(dx);
    if (along <= 4) continue;
    const score = along + across * 2;
    if (score < bestScore) { bestScore = score; best = i; }
  }
  return best;
}
