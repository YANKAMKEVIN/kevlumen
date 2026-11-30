/**
 * Fixtures de conformité : le jeu web (TypeScript) est la référence exécutable.
 * Ce script en tire des cas figés (niveaux, rayons, règles d'une partie, solveur, progression,
 * sauvegarde) que la version native Kotlin doit reproduire à l'identique. Un test Vitest
 * (`tests/unit/natif-fixtures.test.ts`) vérifie que les fichiers commités sont à jour : toute
 * évolution du moteur web casse la CI tant que les fixtures (et donc le natif) ne suivent pas.
 *
 *   npm run natif:fixtures      # régénère natif/spec/*.json
 */
import { CHAPTERS, LEVELS } from '../../src/engine/levels';
import { maxUnlocked, nextUnfinished, recordWin, starsFor, totals } from '../../src/engine/progress';
import { Puzzle, buildTray, orientations, pieceKey, startGrid, type PuzzleEvent } from '../../src/engine/puzzle';
import {
  defaults, isValid, isValidPartie, migrate, parse, type SaveData,
} from '../../src/engine/save';
import { bits, incomingDir, isWin, trace } from '../../src/engine/sim';
import { checkSolution, solve, solveAny } from '../../src/engine/solver';
import type { Cell, Grid, Level, Trace, TrayPiece } from '../../src/engine/types';

type Json = unknown;

/** Générateur mulberry32, identique à celui du kit natif (kit:core Mulberry32). */
export function mulberry32(seed: number): () => number {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** Une case sous forme normalisée (champs absents omis, drapeaux en booléens). */
export function cellJson(g: Cell | null): Json {
  if (!g) return null;
  const o: Record<string, unknown> = { t: g.t };
  if (g.o !== undefined) o.o = g.o;
  if (g.c !== undefined) o.c = g.c;
  if (g.d !== undefined) o.d = g.d;
  if (g.fixed) o.fixed = true;
  if (g.rot) o.rot = true;
  return o;
}

const gridJson = (g: Grid): Json => g.map(cellJson);
/** Plateau creux : seulement les cases occupées, [case, pièce]. */
const sparse = (g: Grid): Json => g.flatMap((c, i) => (c ? [[i, cellJson(c)]] : []));

/** Rayons : segments, couleurs reçues, cases éclairées et distances d'arrivée (dans l'ordre d'insertion). */
export function traceJson(t: Trace): Json {
  return { segs: t.segs, hits: [...t.hits.entries()], lit: [...t.lit], hd: [...t.hd.entries()] };
}

/** Plateau au hasard : pièces de la réserve posées sur des cases libres, orientations au hasard. */
function randomGrid(L: Level, r: () => number): Grid {
  const g = startGrid(L);
  for (const c of g) if (c && c.rot) c.o = Math.floor(r() * orientations(c.t));
  for (const p of L.tray) {
    if (r() < 0.25) continue;
    const free = g.flatMap((c, i) => (c ? [] : [i]));
    if (!free.length) break;
    const i = free[Math.floor(r() * free.length)] as number;
    const cell: Cell = { t: p.t, o: Math.floor(r() * orientations(p.t)) };
    if (p.c !== undefined) cell.c = p.c;
    g[i] = cell;
  }
  return g;
}

/** Plateau résolu par la solution enregistrée. */
function solvedGrid(L: Level): Grid {
  const g = startGrid(L);
  for (const s of L.sol) {
    const cell: Cell = { t: s.t ?? '', o: s.o ?? 0 };
    if (s.c !== undefined) cell.c = s.c;
    g[s.y * L.w + s.x] = cell;
  }
  for (const s of L.solRot ?? []) { const c = g[s.y * L.w + s.x]; if (c) c.o = s.o; }
  return g;
}

/** Simulation des rayons : départ, solution et plateaux au hasard de chaque niveau. */
function raysFixture(): Json {
  const cases: Json[] = [];
  LEVELS.forEach((L, li) => {
    const r = mulberry32(500 + li);
    const grids = [startGrid(L), solvedGrid(L), ...Array.from({ length: 6 }, () => randomGrid(L, r))];
    for (const grid of grids) {
      const tr = trace(L, grid);
      cases.push({
        level: li, grid: gridJson(grid), trace: traceJson(tr), win: isWin(L, grid, tr),
        incoming: grid.map((_, i) => incomingDir(L, tr, i)),
      });
    }
  });
  // Boucle de rayons (garde-fou) : quatre miroirs qui se renvoient un rayon blanc.
  const loop: Grid = new Array(9).fill(null);
  loop[0] = { t: 'spl', o: 1 }; loop[2] = { t: 'mir', o: 0 }; loop[6] = { t: 'mir', o: 0 }; loop[8] = { t: 'mir', o: 1 };
  loop[3] = { t: 'src', c: 7, d: 3, fixed: true };
  const L3 = { w: 3, h: 3 };
  cases.push({ level: -1, w: 3, h: 3, grid: gridJson(loop), trace: traceJson(trace(L3, loop)), win: isWin(L3, loop, trace(L3, loop)), incoming: loop.map((_, i) => incomingDir(L3, trace(L3, loop), i)) });
  return { bits: Array.from({ length: 8 }, (_, c) => bits(c)), cases };
}

/** État d'une partie ; les rayons complets seulement si demandés (sinon les couleurs reçues). */
function puzzleState(p: Puzzle, full = false): Json {
  const base = { cells: sparse(p.grid), tray: p.tray.map(s => s.n), moves: p.moves, hints: p.hintsUsed, won: p.won, hist: p.historySize };
  return full ? { ...base, trace: traceJson(p.trace) } : { ...base, hits: [...p.trace.hits.entries()], segs: p.trace.segs.length };
}

const eventJson = (e: PuzzleEvent): Json => ({ ...e });

/** Une suite d'actions au hasard (valides ou non) sur un niveau, avec l'état après chacune. */
function scriptFor(li: number, seed: number, length: number): Json {
  const L = LEVELS[li] as Level;
  const r = mulberry32(seed);
  const events: Json[] = [];
  const p = new Puzzle(L, li, e => events.push(eventJson(e)));
  const steps: Json[] = [];
  const pick = <T>(xs: T[]): T => xs[Math.floor(r() * xs.length)] as T;
  for (let k = 0; k < length; k++) {
    events.length = 0;
    const n = L.w * L.h;
    const roll = r();
    let op: Json, ret: Json = null;
    if (roll < 0.3 && p.tray.length) {
      const slot = Math.floor(r() * (p.tray.length + 1)) - (r() < 0.1 ? 1 : 0);
      const s = p.tray[slot];
      const proto: TrayPiece = s ? { t: s.t, c: s.c } : { t: 'mir' };
      const o = Math.floor(r() * orientations(proto.t));
      const i = Math.floor(r() * (n + 2)) - 1;
      op = { op: 'place', slot, i, o };
      ret = slot >= 0 ? p.place(proto, o, i, slot) : false;
    } else if (roll < 0.45) {
      const mobile = p.grid.flatMap((g, i) => (g && !g.fixed ? [i] : []));
      const i = mobile.length && r() < 0.85 ? pick(mobile) : Math.floor(r() * n);
      const g = p.pickUp(i);
      if (g) {
        const free = p.grid.flatMap((c, j) => (c ? [] : [j]));
        if (r() < 0.6 && free.length) {
          const to = pick(free), o = Math.floor(r() * orientations(g.t));
          op = { op: 'move', i, to, o };
          ret = p.place({ t: g.t, c: g.c }, o, to, -1, true);
        } else {
          op = { op: 'return', i };
          p.returnPiece({ t: g.t, c: g.c });
          ret = true;
        }
      } else { op = { op: 'pickup', i }; ret = false; }
    } else if (roll < 0.65) {
      const occupied = p.grid.flatMap((g, i) => (g ? [i] : []));
      const i = r() < 0.85 && occupied.length ? pick(occupied) : Math.floor(r() * n);
      op = { op: 'rotate', i };
      ret = p.rotateAt(i);
    } else if (roll < 0.78) {
      op = { op: 'undo' }; ret = p.undo();
    } else if (roll < 0.84) {
      op = { op: 'hint' }; ret = p.useHint();
    } else if (roll < 0.88) {
      op = { op: 'computeHint' }; ret = p.computeHint();
    } else if (roll < 0.92) {
      op = { op: 'reset' }; ret = p.reset();
    } else if (roll < 0.96) {
      op = { op: 'declareWin' }; ret = p.declareWin();
    } else {
      op = { op: 'save' }; ret = p.toSave();
    }
    steps.push({ op, ret: ret === undefined ? null : ret, events: [...events], state: puzzleState(p) });
  }
  return { level: li, seed, steps };
}

/** Chaque niveau joué par sa solution enregistrée, comme un joueur, puis gagné. */
function solutionRun(li: number): Json {
  const L = LEVELS[li] as Level;
  const p = new Puzzle(L, li);
  const hints: Json[] = [p.computeHint()];
  for (const s of L.solRot ?? []) {
    const i = p.idx(s.x, s.y);
    let guard = 0;
    while ((p.grid[i]?.o ?? 0) !== s.o && guard++ < 4) p.rotateAt(i);
    hints.push(p.computeHint());
  }
  for (const s of L.sol) {
    const slot = p.tray.findIndex(t => t.k === pieceKey({ t: s.t ?? '', c: s.c }));
    p.place({ t: s.t ?? '', c: s.c }, s.o ?? 0, p.idx(s.x, s.y), slot);
    hints.push(p.computeHint());
  }
  return { level: li, solved: p.isSolved(), declared: p.declareWin(), afterWin: { undo: p.undo(), reset: p.reset(), hint: p.useHint(), save: p.toSave() }, hints, state: puzzleState(p, true) };
}

/** Parties sauvegardées : aller-retour toSave/restore, et sauvegardes incohérentes refusées. */
function restoreFixture(): Json {
  const cases: Json[] = [];
  LEVELS.forEach((L, li) => {
    const r = mulberry32(900 + li);
    const p = new Puzzle(L, li);
    for (let k = 0; k < 6; k++) {
      const s = p.tray.findIndex(t => t.n > 0);
      if (s < 0) break;
      const free = p.grid.flatMap((c, j) => (c ? [] : [j]));
      const slot = p.tray[s];
      if (slot) p.place({ t: slot.t, c: slot.c }, Math.floor(r() * orientations(slot.t)), free[Math.floor(r() * free.length)] as number, s);
    }
    const rotIdx = p.grid.flatMap((g, i) => (g && g.fixed && g.rot ? [i] : []));
    for (const i of rotIdx) p.rotateAt(i);
    if (r() < 0.5) p.useHint();
    const saved = p.toSave();
    const q = new Puzzle(L, li);
    const ok = saved ? q.restore(saved) : false;
    cases.push({ level: li, saved, ok, state: puzzleState(q) });
  });
  const L0 = LEVELS[0] as Level;
  const bad = [
    { placed: [[24, 'mir', 0]], rot: [], moves: 1, hints: 0 },
    { placed: [[22, 'mir', 0]], rot: [], moves: 1, hints: 0 },
    { placed: [[3, 'spl', 0]], rot: [], moves: 1, hints: 0 },
    { placed: [[3, 'mir', 2]], rot: [], moves: 1, hints: 0 },
    { placed: [[3, 'mir', 0], [4, 'mir', 1]], rot: [], moves: 2, hints: 0 },
    { placed: [[99, 'mir', 0]], rot: [], moves: 1, hints: 0 },
    { placed: [], rot: [[22, 1]], moves: 1, hints: 0 },
    { placed: [[3, 'mir', 1]], rot: [], moves: 4, hints: 2 },
  ];
  const refused = bad.map(s => {
    const q = new Puzzle(L0, 0);
    return { saved: s, ok: q.restore(s as never), state: puzzleState(q) };
  });
  const L1 = LEVELS[1] as Level;
  const rotBad = [{ placed: [], rot: [[24, 0]], moves: 1, hints: 0 }, { placed: [], rot: [[24, 3]], moves: 1, hints: 0 }, { placed: [], rot: [[10, 0]], moves: 1, hints: 0 }]
    .map(s => { const q = new Puzzle(L1, 1); return { saved: s, ok: q.restore(s as never), state: puzzleState(q) }; });
  return { cases, refused: [...refused, ...rotBad] };
}

function puzzleFixture(): Json {
  const trays = LEVELS.map(L => buildTray(L.tray));
  const scripts = LEVELS.flatMap((_, li) => [scriptFor(li, 3000 + li, 50), scriptFor(li, 7000 + li * 13, 30)]);
  return { trays, scripts, solutions: LEVELS.map((_, li) => solutionRun(li)), restore: restoreFixture() };
}

/** Solveur : mêmes nœuds visités, même solution trouvée, dans les deux ordres de décision. */
function solverFixture(): Json {
  const runs = LEVELS.flatMap((L, li) => (['near', 'far'] as const).map(strategy => {
    const r = solve(L, { strategy, maxNodes: 200_000 });
    return { level: li, strategy, nodes: r.nodes, aborted: r.aborted, solution: r.solution };
  }));
  const any = LEVELS.map((L, li) => {
    const r = solveAny(L);
    return { level: li, nodes: r.nodes, aborted: r.aborted, solution: r.solution };
  });
  const L0 = LEVELS[0] as Level;
  const checks = [
    { place: L0.sol, rotate: [], ok: checkSolution(L0, L0.sol) },
    { place: [{ x: 4, y: 4, t: 'mir', o: 1 }], rotate: [], ok: checkSolution(L0, [{ x: 4, y: 4, t: 'mir', o: 1 }]) },
    { place: [{ x: 5, y: 4, t: 'mir', o: 0 }], rotate: [], ok: checkSolution(L0, [{ x: 5, y: 4, t: 'mir', o: 0 }]) },
    { place: [{ x: 2, y: 4, t: 'mir', o: 0 }], rotate: [], ok: checkSolution(L0, [{ x: 2, y: 4, t: 'mir', o: 0 }]) },
    { place: [{ x: 4, y: 4, t: 'spl', o: 0 }], rotate: [], ok: checkSolution(L0, [{ x: 4, y: 4, t: 'spl', o: 0 }]) },
    { place: [], rotate: [{ x: 4, y: 4, o: 0 }], ok: checkSolution(L0, [], [{ x: 4, y: 4, o: 0 }]) },
  ];
  return { runs, any, checks };
}

/** Progression : étoiles, victoires, déblocage, totaux. */
function progressFixture(): Json {
  const p = { done: {} as Record<string, number> };
  const r = mulberry32(31);
  const steps: Json[] = [];
  for (let k = 0; k < 40; k++) {
    const level = Math.floor(r() * 30), hints = Math.floor(r() * 4);
    const stars = recordWin(p, level, hints);
    steps.push({ level, hints, stars, done: { ...p.done }, next: nextUnfinished(p, 30), max: maxUnlocked(p, 30), totals: totals(p) });
  }
  const all = { done: Object.fromEntries(Array.from({ length: 30 }, (_, i) => [String(i), 3])) };
  return {
    starsFor: [0, 1, 2, 3, 7].map(h => [h, starsFor(h)]),
    empty: { next: nextUnfinished({ done: {} }, 30), max: maxUnlocked({ done: {} }, 30), totals: totals({ done: {} }) },
    complete: { next: nextUnfinished(all, 30), max: maxUnlocked(all, 30), totals: totals(all) },
    steps,
  };
}

/** Sauvegarde : migrations, validation, parties abîmées écartées, ancien format, écriture. */
function saveFixture(): Json {
  const texts: string[] = [
    '', 'pas du json', 'null', '[]', '42', '{}',
    '{"version":1,"done":{"0":3,"4":2},"snd":false}',
    '{"version":1,"done":{"0":3}}',
    '{"version":2,"done":{"1":1},"settings":{"sound":true}}',
    '{"version":2,"done":{},"settings":"x"}',
    '{"version":3,"done":{"0":3,"29":1},"settings":{"sound":false,"reducedFx":true},"parties":{"3":{"placed":[[12,"mir",1]],"rot":[[7,0]],"moves":5,"hints":1}}}',
    '{"version":3,"done":{},"settings":{"sound":true,"reducedFx":null},"parties":{"2":{"placed":[[1,"zzz",0]],"rot":[],"moves":1,"hints":0},"5":{"placed":[[3,"flt4",3]],"rot":[],"moves":2,"hints":0}}}',
    '{"version":3,"done":{"30":2},"settings":{"sound":true,"reducedFx":null},"parties":{}}',
    '{"version":3,"done":{"2":4},"settings":{"sound":true,"reducedFx":null},"parties":{}}',
    '{"version":3,"done":{"2":2.5},"settings":{"sound":true,"reducedFx":null},"parties":{}}',
    '{"version":3,"done":{},"settings":{"sound":"oui","reducedFx":null},"parties":{}}',
    '{"version":3,"done":{},"settings":{"sound":true,"reducedFx":"non"},"parties":{}}',
    '{"version":3,"done":{},"settings":{"sound":true,"reducedFx":false},"parties":[]}',
    '{"version":3,"done":{},"settings":{"sound":true,"reducedFx":false},"parties":{"40":{"placed":[],"rot":[],"moves":0,"hints":0},"x":{}}}',
    '{"version":3,"done":{},"settings":{"sound":true,"reducedFx":false},"parties":{"1":{"placed":[[300,"mir",0]],"rot":[],"moves":0,"hints":0},"2":{"placed":[],"rot":[[1,4]],"moves":0,"hints":0},"3":{"placed":[],"rot":[],"moves":-1,"hints":0},"4":{"placed":[[1,"mir"]],"rot":[],"moves":0,"hints":0},"6":{"placed":[],"rot":[],"moves":1.5,"hints":0}}}',
    '{"version":4,"done":{}}',
    '{"version":0,"done":{}}',
    '{"version":"3","done":{}}',
  ];
  const parsed = texts.map(text => ({ text, out: parse(text) }));
  const partieChecks: Json[] = [
    { placed: [], rot: [], moves: 0, hints: 0 },
    { placed: [[0, 'flt7', 3]], rot: [[255, 3]], moves: 1e6, hints: 1e4 },
    { placed: [[0, 'flt8', 0]], rot: [], moves: 0, hints: 0 },
    { placed: [[0, 'flt', 0]], rot: [], moves: 0, hints: 0 },
    { placed: [[256, 'mir', 0]], rot: [], moves: 0, hints: 0 },
    { placed: [], rot: [], moves: 1e6 + 1, hints: 0 },
    { placed: [], rot: [], moves: 0, hints: 1e4 + 1 },
    { placed: [], rot: [[1, 1, 1]], moves: 0, hints: 0 },
    { placed: 'x', rot: [], moves: 0, hints: 0 },
  ].map(v => ({ value: v, ok: isValidPartie(v) }));
  const migrations = [
    { version: 1, done: { 0: 3 }, snd: false }, { version: 1, done: {} }, { version: 2, done: {}, settings: { sound: false } },
    { version: 2, done: {}, settings: 'x' }, { version: 3, done: {}, settings: { sound: true, reducedFx: null }, parties: {} },
    { version: 5 }, { done: {} },
  ].map(raw => ({ raw, out: migrate(raw), valid: isValid(migrate(raw)) }));
  const d: SaveData = defaults();
  d.done['0'] = 3; d.done['7'] = 1; d.settings.sound = false; d.settings.reducedFx = true;
  d.parties['4'] = { placed: [[10, 'mir', 1], [11, 'flt2', 0]], rot: [[3, 1]], moves: 7, hints: 2 };
  return { parsed, partieChecks, migrations, written: { data: d, encoded: JSON.stringify(d) } };
}

export function buildFixtures(): Record<string, Json> {
  return {
    niveaux: { levels: LEVELS, chapters: CHAPTERS },
    rayons: raysFixture(),
    partie: puzzleFixture(),
    solveur: solverFixture(),
    progression: progressFixture(),
    sauvegarde: saveFixture(),
  };
}

/** Sérialisation stable (une ligne, pour des fichiers compacts). */
export const serialize = (x: Json): string => JSON.stringify(x) + '\n';
