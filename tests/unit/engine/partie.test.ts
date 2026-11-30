// Partie en cours : ce que Puzzle.toSave() garde et ce que Puzzle.restore() accepte.
import { describe, expect, test } from 'vitest';
import { LEVELS } from '../../../src/engine/levels';
import { Puzzle } from '../../../src/engine/puzzle';
import { defaults, isValid, isValidPartie } from '../../../src/engine/save';
import { playSolution } from '../helpers';

// niveau 4 « Lumière blanche » : 6×6, deux miroirs en réserve, miroir fixe orientable en (1,0) (case 1), mur en case 6
const N = 3;
const fresh = (): Puzzle => new Puzzle(LEVELS[N], N);
const firstFree = (p: Puzzle, from = 0): number => p.grid.findIndex((g, i) => i >= from && !g);

describe('toSave', () => {
  test('niveau comme neuf : rien à garder', () => expect(fresh().toSave()).toBeNull());

  test('pièce posée, pièce fixe tournée, coups et indices', () => {
    const p = fresh();
    const a = firstFree(p);
    p.place({ t: 'mir' }, 1, a, 0);
    p.rotateAt(1);
    p.useHint();
    const s = p.toSave();
    expect(s).toEqual({ placed: [[a, 'mir', 1]], rot: [[1, 0]], moves: 2, hints: 1 });
    expect(isValidPartie(s)).toBe(true);
    expect(isValid({ ...defaults(), parties: { [N]: s } })).toBe(true);
  });

  test('une pièce fixe revenue à son orientation de départ n\'est pas notée', () => {
    const p = fresh();
    p.rotateAt(1); p.rotateAt(1);
    expect(p.toSave()).toEqual({ placed: [], rot: [], moves: 2, hints: 0 });
  });

  test('un indice seul suffit à garder la partie (il coûte une étoile)', () => {
    const p = fresh();
    p.useHint();
    expect(p.toSave()).toEqual({ placed: [], rot: [], moves: 0, hints: 1 });
  });

  test('niveau gagné : rien à garder', () => {
    const p = playSolution(N);
    expect(p.declareWin()).toBe(true);
    expect(p.toSave()).toBeNull();
  });

  test('un filtre est gardé avec sa couleur', () => {
    const i = LEVELS.findIndex(L => L.tray.some(t => t.t === 'flt'));
    const p = new Puzzle(LEVELS[i], i);
    const slot = p.tray.findIndex(t => t.t === 'flt');
    const a = firstFree(p);
    p.place({ t: 'flt', c: p.tray[slot].c }, 0, a, slot);
    expect(p.toSave()?.placed).toEqual([[a, p.tray[slot].k, 0]]);
  });
});

describe('restore', () => {
  test('aller-retour : même plateau, même réserve, mêmes coups et indices, mêmes rayons', () => {
    const p = fresh();
    const a = firstFree(p), b = firstFree(p, a + 1);
    p.place({ t: 'mir' }, 0, a, 0); p.place({ t: 'mir' }, 1, b, 0); p.rotateAt(1); p.useHint();
    const q = fresh();
    expect(q.restore(p.toSave()!)).toBe(true);
    expect(q.grid).toEqual(p.grid);
    expect(q.tray).toEqual(p.tray);
    expect(q.moves).toBe(p.moves);
    expect(q.hintsUsed).toBe(1);
    expect(q.trace.segs).toEqual(p.trace.segs);
    expect(q.toSave()).toEqual(p.toSave());
  });

  test('l\'historique d\'annulation repart de zéro', () => {
    const p = fresh();
    p.place({ t: 'mir' }, 0, firstFree(p), 0);
    const q = fresh();
    q.restore(p.toSave()!);
    expect(q.historySize).toBe(0);
    expect(q.undo()).toBe(false);
  });

  test('chacun des 30 niveaux : la solution sauvegardée juste avant la victoire est reprise et gagne', () => {
    for (let i = 0; i < LEVELS.length; i++) {
      const p = playSolution(i);
      const q = new Puzzle(LEVELS[i], i);
      expect(q.restore(p.toSave()!), `niveau ${i + 1}`).toBe(true);
      expect(q.isSolved(), `niveau ${i + 1}`).toBe(true);
    }
  });

  const refus: [string, (free: number) => Parameters<Puzzle['restore']>[0]][] = [
    ['case déjà occupée par une pièce du niveau', () => ({ placed: [[6, 'mir', 0]], rot: [], moves: 1, hints: 0 })],
    ['case hors du plateau', () => ({ placed: [[36, 'mir', 0]], rot: [], moves: 1, hints: 0 })],
    ['deux pièces sur la même case', f => ({ placed: [[f, 'mir', 0], [f, 'mir', 1]], rot: [], moves: 2, hints: 0 })],
    ['pièce absente de la réserve', f => ({ placed: [[f, 'pri', 0]], rot: [], moves: 1, hints: 0 })],
    ['plus de pièces que la réserve', f => ({ placed: [[f, 'mir', 0], [f + 1, 'mir', 0], [f + 2, 'mir', 0]], rot: [], moves: 3, hints: 0 })],
    ['orientation impossible pour un miroir', f => ({ placed: [[f, 'mir', 2]], rot: [], moves: 1, hints: 0 })],
    ['pièce fixe qui ne tourne pas', () => ({ placed: [], rot: [[6, 1]], moves: 1, hints: 0 })],
    ['case vide notée comme tournée', f => ({ placed: [], rot: [[f, 1]], moves: 1, hints: 0 })],
  ];
  test.each(refus)('refusée (le niveau reste neuf) : %s', (_n, make) => {
    const p = fresh();
    const before = structuredClone({ grid: p.grid, tray: p.tray });
    expect(p.restore(make(firstFree(p)))).toBe(false);
    expect({ grid: p.grid, tray: p.tray }).toEqual(before);
    expect(p.moves).toBe(0);
    expect(p.toSave()).toBeNull();
  });

  test('refusée sur une partie déjà gagnée', () => {
    const p = playSolution(N);
    p.declareWin();
    expect(p.restore({ placed: [], rot: [], moves: 0, hints: 0 })).toBe(false);
  });
});
