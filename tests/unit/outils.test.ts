// Les outils de fabrication des niveaux (outils/, TypeScript) utilisent la simulation du jeu.
// Ils doivent refabriquer exactement les niveaux du jeu : sinon une retouche d'une recette ou du
// générateur changerait des niveaux sans qu'on le voie. Les niveaux rapides à refabriquer sont
// vérifiés ici ; tous les 30 le sont par `npm run niveaux:verifier` (job « niveaux » de la CI).
import { describe, expect, test } from 'vitest';
import { fabriquer } from '../../outils/build';
import { RECETTES } from '../../outils/chapitres';
import { countSolutions } from '../../outils/compter';
import { generate, makeGrid, RNG, shuffle } from '../../outils/gen';
import { LEVELS } from '../../src/engine/levels';
import { isWin, trace } from '../../src/engine/sim';

const RAPIDES = [0, 1, 2, 3, 4, 7, 11, 14, 15, 18, 19, 20];

test('une recette par niveau, mêmes noms et mêmes aides que le jeu', () => {
  expect(RECETTES.length).toBe(LEVELS.length);
  RECETTES.forEach(([name, hint], i) => { expect(name).toBe(LEVELS[i].name); expect(hint).toBe(LEVELS[i].hint); });
});

test.each(RAPIDES.map(i => [i + 1, LEVELS[i].name, i] as const))('niveau %i « %s » refabriqué à l\'identique', (_n, _name, i) => {
  expect(JSON.stringify(fabriquer(i, () => {}))).toBe(JSON.stringify(LEVELS[i]));
});

describe('générateur', () => {
  test('RNG : déterministe, dans [0, 1)', () => {
    const a = RNG(42), b = RNG(42);
    const xs = Array.from({ length: 1000 }, () => a());
    expect(xs).toEqual(Array.from({ length: 1000 }, () => b()));
    expect(xs.every(x => x >= 0 && x < 1)).toBe(true);
    expect(new Set(xs).size).toBeGreaterThan(990);
  });

  test('shuffle garde les éléments', () => {
    expect(shuffle(RNG(1), [1, 2, 3, 4, 5]).sort()).toEqual([1, 2, 3, 4, 5]);
  });

  test('même recette + même graine = même niveau ; graine différente = autre niveau', () => {
    const cfg = RECETTES[6][2];
    expect(generate(cfg, 123)).toEqual(generate(cfg, 123));
    expect(JSON.stringify(generate(cfg, 123))).not.toBe(JSON.stringify(generate(cfg, 124)));
  });

  test.each([0, 7, 11, 14, 18])('recette du niveau %i : les niveaux générés sont faisables, pas gagnés d\'avance, sans pièce inutile', li => {
    const cfg = RECETTES[li][2];
    for (let s = 0; s < 8; s++) {
      const L = generate(cfg, 1000 + s);
      if (!L) continue;
      const start = makeGrid(L);
      expect(isWin(L, start, trace(L, start))).toBe(false);
      const g = makeGrid(L);
      for (const p of L.sol) g[p.y * L.w + p.x] = { t: p.t as string, o: p.o, c: p.c };
      for (const p of L.solRot || []) (g[p.y * L.w + p.x] as { o?: number }).o = p.o;
      expect(isWin(L, g, trace(L, g))).toBe(true);
      for (const p of L.sol) {
        const i = p.y * L.w + p.x, keep = g[i];
        g[i] = null;
        expect(isWin(L, g, trace(L, g))).toBe(false);
        g[i] = keep;
      }
    }
  });

  test('compteur de solutions : le niveau 1 en a une seule, trouvée vite', () => {
    const r = countSolutions(LEVELS[0]);
    expect(r.sols).toBe(1);
    expect(r.aborted).toBe(false);
    expect(r.solList).toHaveLength(1);
  });

  test('compteur de solutions : limite de nœuds respectée', () => {
    const r = countSolutions(LEVELS[29], { maxNodes: 50 });
    expect(r.aborted).toBe(true);
    expect(r.nodes).toBeLessThanOrEqual(52);
  });
});
