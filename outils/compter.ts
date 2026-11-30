/**
 * Compte les solutions d'un niveau (outil de fabrication) : sert à garder les niveaux qui n'ont
 * qu'une ou deux solutions. Recherche en profondeur sur les cases éclairées, limitée en nœuds.
 * (Le solveur du jeu, src/engine/solver.ts, vérifie seulement qu'un niveau est faisable.)
 */
import { isWin, trace } from '../src/engine/sim';
import type { Grid, Level, TrayPiece } from '../src/engine/types';
import { makeGrid, NORI, pieceKey } from './gen';

export interface CountOptions { maxNodes?: number; maxSol?: number }
export interface CountResult { nodes: number; sols: number; aborted: boolean; firstSolNodes: number; solList: string[] }

export function countSolutions(L: Level, opts: CountOptions = {}): CountResult {
  const maxNodes = opts.maxNodes || 150000, maxSol = opts.maxSol || 50;
  const base = makeGrid(L);
  const rotIdx: number[] = [];
  base.forEach((g, i) => { if (g && g.rot) rotIdx.push(i); });
  const trayCount: Record<string, number> = {}, trayProto: Record<string, TrayPiece> = {};
  for (const p of L.tray) { const k = pieceKey(p); trayCount[k] = (trayCount[k] || 0) + 1; trayProto[k] = p; }
  const keys = Object.keys(trayCount);
  let nodes = 0, firstSolNodes = -1, aborted = false;
  const sols = new Set<string>(), memo = new Set<string>(), solList: string[] = [];
  // toutes les combinaisons d'orientation des pièces fixes orientables
  const combos: number[][] = [];
  (function rec(i: number, acc: number[]): void {
    if (i === rotIdx.length) { combos.push(acc.slice()); return; }
    const g = base[rotIdx[i]];
    for (let o = 0; o < NORI[g?.t ?? '']; o++) { acc.push(o); rec(i + 1, acc); acc.pop(); }
  })(0, []);

  /** Solution trouvée : on retire les pièces inutiles pour ne compter que des solutions minimales. */
  function record(grid: Grid, placed: string[], rotKey: string): void {
    const pl = placed.slice(); const saved: [number, Grid[number]][] = [];
    let changed = true;
    while (changed) {
      changed = false;
      for (let j = 0; j < pl.length; j++) {
        const ii = +pl[j].split(':')[0]; const sv = grid[ii];
        grid[ii] = null;
        if (isWin(L, grid, trace(L, grid))) { saved.push([ii, sv]); pl.splice(j, 1); changed = true; break; }
        grid[ii] = sv;
      }
    }
    for (const [ii, sv] of saved) grid[ii] = sv;
    const key = rotKey + '|' + pl.sort().join(';');
    if (!sols.has(key)) { sols.add(key); solList.push(key); if (firstSolNodes < 0) firstSolNodes = nodes; }
  }

  function dfs(grid: Grid, placed: string[], rotKey: string): void {
    if (nodes++ > maxNodes) { aborted = true; return; }
    if (sols.size >= maxSol) return;
    const tr = trace(L, grid);
    if (isWin(L, grid, tr)) { record(grid, placed, rotKey); return; }
    for (const i of tr.lit) {
      if (grid[i]) continue;
      for (const k of keys) {
        if (!trayCount[k]) continue;
        const pr = trayProto[k];
        for (let o = 0; o < NORI[pr.t]; o++) {
          const pk = i + ':' + k + ':' + o; const np = placed.concat([pk]);
          const mk = rotKey + '|' + np.slice().sort().join(';');
          if (memo.has(mk)) continue;
          memo.add(mk);
          grid[i] = { t: pr.t, o, c: pr.c }; trayCount[k]--;
          dfs(grid, np, rotKey);
          grid[i] = null; trayCount[k]++;
          if (aborted || sols.size >= maxSol) return;
        }
      }
    }
  }

  for (const cb of combos) {
    const grid = base.map(g => (g ? Object.assign({}, g) : null));
    rotIdx.forEach((ix, j) => { (grid[ix] as { o?: number }).o = cb[j]; });
    dfs(grid, [], cb.join(','));
    if (aborted) break;
  }
  return { nodes, sols: sols.size, aborted, firstSolNodes, solList };
}
