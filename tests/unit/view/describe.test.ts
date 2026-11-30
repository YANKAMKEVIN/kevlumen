import { describe, expect, test } from 'vitest';
import { trace } from '../../../src/engine/sim';
import { cellPos, describeCell, moveCursor, orientationText, pieceName } from '../../../src/view/describe';
import { burstCount, fx } from '../../../src/view/fx';
import { level } from '../helpers';

describe('noms et orientations', () => {
  test.each([
    ['src', 7, 'source blanche'], ['src', 4, 'source bleue'], ['src', 2, 'source verte'],
    ['crys', 5, 'cristal magenta'], ['crys', 3, 'cristal jaune'], ['flt', 1, 'filtre rouge'],
    ['dark', undefined, 'cristal d’ombre'], ['wall', undefined, 'mur'], ['mir', undefined, 'miroir'],
    ['spl', undefined, 'séparateur'], ['pri', undefined, 'prisme'], ['???', undefined, 'pièce'],
  ])('%s (%s) : %s', (t, c, nom) => expect(pieceName(t, c)).toBe(nom));

  test('orientations', () => {
    expect(orientationText({ t: 'mir', o: 0 })).toBe('penché comme /');
    expect(orientationText({ t: 'spl', o: 1 })).toBe('penché comme \\');
    expect(orientationText({ t: 'pri', o: 0 })).toBe('reçoit la lumière de la gauche');
    expect(orientationText({ t: 'pri', o: 3 })).toBe('reçoit la lumière du bas');
    expect(orientationText({ t: 'src', d: 1 })).toBe('éclaire vers le bas');
    expect(orientationText({ t: 'wall' })).toBe('');
  });

  test('position comptée depuis 1', () => {
    expect(cellPos(0, 5)).toBe('colonne 1, ligne 1');
    expect(cellPos(7, 5)).toBe('colonne 3, ligne 2');
  });
});

describe('describeCell', () => {
  // source rouge en (0,0) vers la droite, cristal rouge en (2,0), cristal d'ombre en (0,1)
  const L = level({ w: 3, h: 2, cells: [{ t: 'src', x: 0, y: 0, c: 1, d: 0 }, { t: 'crys', x: 2, y: 0, c: 1 }, { t: 'dark', x: 0, y: 1 }] });
  const grid = [{ t: 'src', c: 1, d: 0, fixed: true }, null, { t: 'crys', c: 1, fixed: true }, { t: 'dark', fixed: true }, null, null];
  const tr = trace(L, grid);
  test('case vide', () => expect(describeCell(null, 1, 3, tr)).toBe('colonne 2, ligne 1 : case vide'));
  test('cristal allumé ou éteint', () => {
    expect(describeCell(grid[2], 2, 3, tr)).toBe('colonne 3, ligne 1 : cristal rouge, allumé');
    expect(describeCell(grid[2], 2, 3, null)).toBe('colonne 3, ligne 1 : cristal rouge, éteint');
  });
  test('cristal d\'ombre', () => expect(describeCell(grid[3], 3, 3, tr)).toBe('colonne 1, ligne 2 : cristal d’ombre, dans le noir'));
  test('pièce mobile et pièce fixe orientable', () => {
    expect(describeCell({ t: 'mir', o: 1 }, 4, 3, tr)).toBe('colonne 2, ligne 2 : miroir, penché comme \\, mobile');
    expect(describeCell({ t: 'pri', o: 2, fixed: true, rot: 1 }, 4, 3, tr)).toBe('colonne 2, ligne 2 : prisme, reçoit la lumière de la droite, fixe, peut tourner');
  });
});

describe('curseur', () => {
  test('première apparition au centre', () => {
    expect(moveCursor(-1, 5, 5, 0, 0)).toBe(12);
    expect(moveCursor(-1, 6, 6, 1, 0)).toBe(21);
  });
  test('déplacements et bords', () => {
    expect(moveCursor(12, 5, 5, 1, 0)).toBe(13);
    expect(moveCursor(12, 5, 5, 0, -1)).toBe(7);
    expect(moveCursor(4, 5, 5, 1, 0)).toBe(4);
    expect(moveCursor(0, 5, 5, -1, -1)).toBe(0);
    expect(moveCursor(24, 5, 5, 0, 1)).toBe(24);
    expect(moveCursor(5, 5, 5, -1, 0)).toBe(5);
  });
});

describe('effets réduits', () => {
  test('quatre fois moins d\'éclats, au moins un', () => {
    fx.reduced = false;
    expect(burstCount(26)).toBe(26);
    fx.reduced = true;
    expect(burstCount(26)).toBe(7);
    expect(burstCount(1)).toBe(1);
    fx.reduced = false;
  });
});
