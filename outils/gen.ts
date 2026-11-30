/**
 * Générateur de niveaux (outil de fabrication, hors du jeu) : pose des sources, des pièces de
 * solution le long des rayons, des cristaux là où la lumière arrive, puis retire la solution
 * pour obtenir le plateau de départ. Utilise la simulation du jeu (src/engine/sim.ts).
 * Déterministe : même configuration + même graine = même niveau (l'ordre des tirages compte,
 * tests/unit/outils.test.ts vérifie que les niveaux du jeu sont refabriqués à l'identique).
 */
import { bits, DX, DY, isWin, trace } from '../src/engine/sim';
import type { Board, Cell, Grid, Level, SolStep, TrayPiece } from '../src/engine/types';

/** Nombre d'orientations par sorte de pièce posable. */
export const NORI: Record<string, number> = { mir: 2, spl: 2, pri: 4, flt: 1 };

/** Configuration d'un niveau à générer (voir outils/chapitres.ts). */
export interface GenConfig {
  w: number;
  h: number;
  /** Couleur de chaque source. */
  src: number[];
  walls?: number;
  /** Pièces de la solution : miroirs, séparateurs, prismes, filtres (par couleur). */
  tray?: { mir?: number; spl?: number; pri?: number; flt?: number[] };
  /** Pièces fixes orientables (sortes). */
  rot?: string[];
  /** Nombre de cristaux [min, max]. */
  crys: [number, number];
  mix?: boolean;
  needColors?: number[];
  darks?: number;
  /** Pièces leurres ajoutées à la réserve. */
  decoy?: (string | TrayPiece)[];
  borderSrc?: boolean;
}

/** Générateur pseudo-aléatoire (mulberry32), valeurs dans [0, 1). */
export function RNG(seed: number): () => number {
  let s = seed;
  return () => {
    s |= 0; s = s + 0x6D2B79F5 | 0;
    let t = Math.imul(s ^ s >>> 15, 1 | s);
    t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
    return ((t ^ t >>> 14) >>> 0) / 4294967296;
  };
}

export const pick = <T>(r: () => number, a: T[]): T => a[(r() * a.length) | 0];

export function shuffle<T>(r: () => number, a: T[]): T[] {
  for (let i = a.length - 1; i > 0; i--) {
    const j = (r() * (i + 1)) | 0;
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

export const pieceKey = (p: TrayPiece): string => (p.t === 'flt' ? 'flt' + p.c : p.t);

/** Plateau de départ d'un niveau (copies des pièces, coordonnées comprises). */
export function makeGrid(L: Level): Grid {
  const g: Grid = new Array(L.w * L.h).fill(null);
  for (const c of L.cells) g[c.y * L.w + c.x] = Object.assign({}, c);
  return g;
}

type GenCell = Cell & { rot?: boolean | number };
interface Cand { i: number; d: number; c: number; w: number }

/** Direction d'un segment de rayon. */
const segDir = (sx: number, sy: number, ex: number, ey: number): number => (sx === ex ? (ey > sy ? 1 : 3) : (ex > sx ? 0 : 2));

/** Tire au sort un élément selon les poids. */
function weighted<T>(r: () => number, items: T[], weight: (t: T) => number): T {
  const tw = items.reduce((a, b) => a + weight(b), 0);
  let rq = r() * tw, q = items[0];
  for (const it of items) { rq -= weight(it); if (rq <= 0) { q = it; break; } }
  return q;
}

/** Génère un niveau, ou null après 400 essais infructueux. */
export function generate(cfg: GenConfig, seed: number): Level | null {
  const r = RNG(seed);
  for (let attempt = 0; attempt < 400; attempt++) {
    const L = attemptLevel(cfg, r);
    if (L) return L;
  }
  return null;
}

function attemptLevel(cfg: GenConfig, r: () => number): Level | null {
  const W = cfg.w, H = cfg.h;
  const grid: (GenCell | null)[] = new Array(W * H).fill(null);
  const empty = (): number[] => { const a: number[] = []; for (let i = 0; i < W * H; i++) if (!grid[i]) a.push(i); return a; };
  const B: Board = { w: W, h: H };
  // murs
  for (let k = 0; k < (cfg.walls || 0); k++) { const e = pick(r, empty()); grid[e] = { t: 'wall' }; }
  // sources
  for (const c of cfg.src) {
    let placed = false;
    for (let t = 0; t < 60 && !placed; t++) {
      const e = pick(r, empty()); const x = e % W, y = (e / W) | 0;
      const border = x === 0 || y === 0 || x === W - 1 || y === H - 1;
      if (cfg.borderSrc !== false && !border && r() < 0.8) continue;
      const ds = shuffle(r, [0, 1, 2, 3]);
      for (const d of ds) {
        const nx = x + DX[d] * 2, ny = y + DY[d] * 2;
        if (nx < 0 || ny < 0 || nx >= W || ny >= H) continue;
        if (grid[(y + DY[d]) * W + x + DX[d]]) continue;
        grid[e] = { t: 'src', d, c }; placed = true; break;
      }
    }
    if (!placed) return null;
  }
  // pièces de la solution, posées une à une sur les rayons
  const pieces: (TrayPiece & { rot?: boolean })[] = []; const T = cfg.tray || {};
  for (let k = 0; k < (T.mir || 0); k++) pieces.push({ t: 'mir' });
  for (let k = 0; k < (T.spl || 0); k++) pieces.push({ t: 'spl' });
  for (let k = 0; k < (T.pri || 0); k++) pieces.push({ t: 'pri' });
  for (const c of (T.flt || [])) pieces.push({ t: 'flt', c });
  const rotPieces = (cfg.rot || []).map(t => ({ t, rot: true }));
  const all = shuffle(r, pieces.concat(rotPieces));
  const placedIdx: number[] = [];
  for (const p of all) {
    const tr = trace(B, grid);
    const cand: Cand[] = [];
    for (const [sx, sy, ex, ey, c, sd] of tr.segs) {
      const d = segDir(sx, sy, ex, ey);
      const len = Math.floor(Math.abs(ex - sx) + Math.abs(ey - sy));
      for (let k = 1; k <= len; k++) {
        const x = sx + DX[d] * k, y = sy + DY[d] * k;
        if (x < 0 || y < 0 || x >= W || y >= H) continue;
        const i = y * W + x;
        if (grid[i]) continue;
        cand.push({ i, d, c, w: (sd + k) * (sd + k) + 1 });
      }
    }
    let cs = cand;
    if (p.t === 'pri') cs = cand.filter(q => bits(q.c) >= 2);
    if (p.t === 'flt') cs = cand.filter(q => (q.c & (p.c as number)) && (q.c & ~(p.c as number)));
    if (!cs.length) return null;
    const q = weighted(r, cs, x => x.w);
    let o = 0;
    if (p.t === 'pri') o = q.d; else if (p.t === 'mir' || p.t === 'spl') o = (r() * 2) | 0;
    grid[q.i] = { t: p.t, o, c: p.c, rot: p.rot };
    placedIdx.push(q.i);
  }
  const crysIdx = placeCrystals(cfg, r, grid, B);
  if (crysIdx.length < cfg.crys[0]) return null;
  let tr = trace(B, grid);
  for (const i of crysIdx) { const h = tr.hits.get(i) || 0; if (!h) return null; (grid[i] as GenCell).c = h; }
  if (cfg.needColors) {
    const set = new Set(crysIdx.map(i => (grid[i] as GenCell).c));
    if (!cfg.needColors.some(c => set.has(c))) return null;
  }
  // toutes les pièces posées sont éclairées
  tr = trace(B, grid);
  if (placedIdx.some(i => !tr.lit.has(i))) return null;
  // chaque pièce est nécessaire : l'enlever casse la victoire
  for (const i of placedIdx) {
    const g = grid[i]; grid[i] = null;
    const won = isWin(B, grid, trace(B, grid));
    grid[i] = g;
    if (won) return null;
  }
  return finish(cfg, r, grid, placedIdx, B);
}

/** Pose les cristaux sur les cases éclairées (de préférence en bout de rayon, ou en couleur mêlée). */
function placeCrystals(cfg: GenConfig, r: () => number, grid: (GenCell | null)[], B: Board): number[] {
  const W = B.w, H = B.h;
  const nC = cfg.crys[0] + ((r() * (cfg.crys[1] - cfg.crys[0] + 1)) | 0);
  const crysIdx: number[] = [];
  for (let k = 0; k < nC; k++) {
    const tr = trace(B, grid);
    const col = new Map<number, number>(); const endp = new Set<number>();
    for (const [sx, sy, ex, ey, c] of tr.segs) {
      const d = segDir(sx, sy, ex, ey);
      for (let j = 1; j <= Math.ceil(Math.abs(ex - sx) + Math.abs(ey - sy)); j++) {
        const x = Math.round(sx + DX[d] * j), y = Math.round(sy + DY[d] * j);
        if (Math.abs(x - sx) > Math.abs(ex - sx) + 0.01 || Math.abs(y - sy) > Math.abs(ey - sy) + 0.01) break;
        if (x < 0 || y < 0 || x >= W || y >= H) continue;
        const i = y * W + x;
        if (grid[i]) continue;
        col.set(i, (col.get(i) || 0) | c);
      }
      // bout du rayon : dernière case vide
      const half = ex % 1 !== 0 || ey % 1 !== 0 ? 1 : 0;
      const fx = Math.round(ex - DX[d] * 0.5 * half), fy = Math.round(ey - DY[d] * 0.5 * half);
      if (fx >= 0 && fy >= 0 && fx < W && fy < H && !grid[fy * W + fx]) endp.add(fy * W + fx);
    }
    const cand: [number, number][] = [];
    for (const [i, c] of col) {
      let w = 1;
      if (endp.has(i)) w += 4;
      if (cfg.mix && bits(c) >= 2) w += 12;
      // loin des sources
      const x = i % W, y = (i / W) | 0;
      let near = false;
      for (let d = 0; d < 4; d++) {
        const nx = x + DX[d], ny = y + DY[d];
        if (nx >= 0 && ny >= 0 && nx < W && ny < H) { const g = grid[ny * W + nx]; if (g && g.t === 'src') near = true; }
      }
      if (near) w *= 0.1;
      cand.push([i, w]);
    }
    if (!cand.length) break;
    const ch = weighted(r, cand, x => x[1])[0];
    grid[ch] = { t: 'crys', c: 0 }; crysIdx.push(ch);
  }
  return crysIdx;
}

/** Retire la solution, dérègle les pièces fixes orientables, ajoute les cristaux d'ombre et la réserve. */
function finish(cfg: GenConfig, r: () => number, grid: (GenCell | null)[], placedIdx: number[], B: Board): Level | null {
  const W = B.w, H = B.h;
  const at = (i: number): GenCell => grid[i] as GenCell;
  const sol: SolStep[] = placedIdx.filter(i => !at(i).rot).map(i => ({ x: i % W, y: (i / W) | 0, t: at(i).t, o: at(i).o, c: at(i).c }));
  const solRot: SolStep[] = placedIdx.filter(i => at(i).rot).map(i => ({ x: i % W, y: (i / W) | 0, o: at(i).o }));
  const init: (GenCell | null)[] = grid.map(g => (g ? Object.assign({}, g) : null));
  for (const s of sol) init[s.y * W + s.x] = null;
  for (const s of solRot) {
    const g = init[s.y * W + s.x] as GenCell, n = NORI[g.t];
    g.o = ((g.o as number) + 1 + ((r() * (n - 1)) | 0)) % n;
  }
  if (cfg.darks) {
    const ti = trace(B, init), ts = trace(B, grid);
    let cands = [...ti.lit].filter(i => !ts.lit.has(i) && !init[i]);
    // sinon, des cases voisines des rayons de la solution
    if (cands.length < cfg.darks) {
      const extra: number[] = [];
      for (const i of ts.lit) {
        const x = i % W, y = (i / W) | 0;
        for (let d = 0; d < 4; d++) {
          const nx = x + DX[d], ny = y + DY[d];
          if (nx < 0 || ny < 0 || nx >= W || ny >= H) continue;
          const j = ny * W + nx;
          if (!ts.lit.has(j) && !grid[j]) extra.push(j);
        }
      }
      cands = cands.concat(shuffle(r, extra));
    }
    cands = [...new Set(cands)];
    if (cands.length < cfg.darks) return null;
    shuffle(r, cands);
    for (let k = 0; k < cfg.darks; k++) { const i = cands[k]; init[i] = { t: 'dark' }; grid[i] = { t: 'dark' }; }
    if (!isWin(B, grid, trace(B, grid))) return null;
  }
  const cells: Level['cells'] = [];
  init.forEach((g, i) => {
    if (!g) return;
    const c: Level['cells'][number] = { t: g.t, x: i % W, y: (i / W) | 0 };
    if (g.o !== undefined) c.o = g.o;
    if (g.c !== undefined) c.c = g.c;
    if (g.d !== undefined) c.d = g.d;
    if (g.rot) c.rot = 1;
    cells.push(c);
  });
  const tray: TrayPiece[] = sol.map(s => (s.t === 'flt' ? { t: 'flt', c: s.c } : { t: s.t as string }));
  for (const dcy of (cfg.decoy || [])) tray.push(typeof dcy === 'string' ? { t: dcy } : dcy);
  const order: Record<string, number> = { mir: 0, spl: 1, pri: 2, flt: 3 };
  tray.sort((a, b) => order[a.t] - order[b.t] || (a.c || 0) - (b.c || 0));
  const Lv: Level = { w: W, h: H, cells, tray, sol, solRot } as Level;
  const tf = trace(B, grid);
  Lv.cov = tf.lit.size / (W * H);
  const xs = [...tf.lit].map(i => i % W), ys = [...tf.lit].map(i => (i / W) | 0);
  Lv.span = (Math.max(...xs) - Math.min(...xs) + 1) * (Math.max(...ys) - Math.min(...ys) + 1) / (W * H);
  // le plateau de départ ne doit pas être déjà gagné
  if (isWin(Lv, init, trace(Lv, init))) return null;
  return Lv;
}
