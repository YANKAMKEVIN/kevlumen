/**
 * Fabrication d'un niveau à partir de sa recette (outil, hors du jeu) : génère des candidats
 * avec des graines fixes, garde ceux qui ont peu de solutions et des rayons qui couvrent le
 * plateau, puis prend celui du rang de difficulté visé. Déterministe : refabrique exactement
 * les niveaux de src/engine/levels.ts (tests/unit/outils.test.ts, npm run niveaux:verifier).
 */
import { isWin, trace } from '../src/engine/sim';
import type { Level } from '../src/engine/types';
import { RECETTES } from './chapitres';
import { countSolutions, type CountResult } from './compter';
import { generate, makeGrid } from './gen';

interface Candidat { L: Level; r: CountResult & { sols: number } }

/** La solution enregistrée gagne-t-elle vraiment ? */
function solutionGagne(L: Level): boolean {
  const g = makeGrid(L);
  for (const p of L.sol) g[p.y * L.w + p.x] = { t: p.t as string, o: p.o, c: p.c };
  for (const p of L.solRot || []) (g[p.y * L.w + p.x] as { o?: number }).o = p.o;
  return isWin(L, g, trace(L, g));
}

/** Fabrique le niveau li (0..29). log reçoit le compte rendu (console.log par défaut). */
export function fabriquer(li: number, log: (...a: unknown[]) => void = console.log): Level {
  const [name, hint, cfg, pct] = RECETTES[li];
  const cands: Candidat[] = [];
  const N = li < 4 ? 60 : (li >= 15 ? 50 : 120);
  const TRIES = (li === 16 || li === 21 || li === 29) ? N * 20 : N * 3;
  const t0 = Date.now();
  for (let s = 0; s < TRIES && cands.length < N; s++) {
    const L = generate(cfg, (li + 1) * 100003 + s * 7919);
    if (!L) continue;
    if (!solutionGagne(L)) { log('BADSOL'); continue; }
    const big = li >= 15;
    const r: Candidat['r'] = countSolutions(L, { maxNodes: big ? 60000 : 100000, maxSol: 30 });
    if (r.aborted && !big) continue;
    if (r.aborted && r.sols === 0) r.sols = 0.5;
    if (r.sols === 0) { log('UNSOLVABLE?', li); continue; }
    cands.push({ L, r });
  }
  const maxS = Math.min(...cands.map(c => c.r.sols));
  // on garde la moitié des candidats dont les rayons s'étendent le plus
  const sp = cands.map(c => (c.L.span as number) + (c.L.cov as number)).sort((a, b) => a - b);
  const med = sp[Math.floor(sp.length * 0.5)];
  const k = cands.filter(c => (c.L.span as number) + (c.L.cov as number) >= med);
  if (k.length >= 3) { cands.length = 0; cands.push(...k); }
  let pool = cands.filter(c => !c.r.aborted && c.r.sols <= Math.max(maxS, li < 6 ? 3 : 2));
  if (pool.length < 3) pool = cands.filter(c => c.r.sols <= 2);
  if (!pool.length) pool = cands.slice().sort((a, b) => a.r.sols - b.r.sols).slice(0, 3);
  pool.sort((a, b) => a.r.nodes - b.r.nodes);
  const ch = pool[Math.min(pool.length - 1, Math.floor(pct * pool.length))];
  const L = ch.L; L.name = name; L.hint = hint;
  log('span', (L.span as number).toFixed(2), 'cov', (L.cov as number).toFixed(2));
  log(li + 1, name, 'cands', cands.length, 'pool', pool.length, 'sols', ch.r.sols, 'nodes', ch.r.nodes, ch.r.aborted ? 'ABORT' : '', (Date.now() - t0) + 'ms');
  return L;
}
