// Manette : boutons à l'appui, directions répétées, bouton voisin dans un écran.
import { describe, expect, it } from 'vitest';
import { directionTenue, PadReader, REPET_DELAI, REPET_PAS, voisin, type PadAction } from '../../../src/view/pad';

/** Manette « standard » : 17 boutons, 4 axes ; `on` liste les boutons enfoncés. */
const pad = (on: number[] = [], axes = [0, 0, 0, 0]) => ({
  buttons: Array.from({ length: 17 }, (_, i) => ({ pressed: on.includes(i) })),
  axes,
});

function lecteur(): { lire: (on: number[], t: number, axes?: number[]) => PadAction[] } {
  const r = new PadReader();
  const out: PadAction[] = [];
  r.lire(pad().buttons, pad().axes, 0, out); // branchement : rien d'enfoncé
  return { lire: (on, t, axes) => { const p = pad(on, axes); r.lire(p.buttons, p.axes, t, out); return [...out]; } };
}

describe('PadReader', () => {
  it('chaque bouton agit une fois à l\'appui, jamais tant qu\'on le garde', () => {
    const l = lecteur();
    expect(l.lire([0], 0.1)).toEqual(['ok']);
    expect(l.lire([0], 0.2)).toEqual([]);
    expect(l.lire([0], 5)).toEqual([]);
    expect(l.lire([], 5.1)).toEqual([]);
    expect(l.lire([0], 5.2)).toEqual(['ok']);
  });

  it('disposition : A, B, X, Y, LB, RB, Select, Start', () => {
    const l = lecteur();
    expect(l.lire([0, 1, 2, 3, 4, 5, 8, 9], 0.1)).toEqual(['ok', 'back', 'remove', 'hint', 'prev', 'next', 'undo', 'menu']);
  });

  it('les gâchettes et le bouton central ne font rien (pas d\'appui accidentel)', () => {
    const l = lecteur();
    expect(l.lire([6, 7, 10, 11, 16], 0.1)).toEqual([]);
  });

  it('une direction agit à l\'appui puis se répète si on la garde', () => {
    const l = lecteur();
    expect(l.lire([15], 1)).toEqual(['right']);
    expect(l.lire([15], 1 + REPET_DELAI - 0.01)).toEqual([]);
    expect(l.lire([15], 1 + REPET_DELAI)).toEqual(['right']);
    expect(l.lire([15], 1 + REPET_DELAI + REPET_PAS - 0.01)).toEqual([]);
    expect(l.lire([15], 1 + REPET_DELAI + REPET_PAS)).toEqual(['right']);
    expect(l.lire([], 3)).toEqual([]);
    expect(l.lire([12], 3.01)).toEqual(['up']);
    expect(l.lire([13], 3.02)).toEqual(['down']);
    expect(l.lire([14], 3.03)).toEqual(['left']);
  });

  it('le stick gauche vise comme la croix, avec un seuil de repos', () => {
    const l = lecteur();
    expect(l.lire([], 0.1, [0.3, 0.2, 0, 0])).toEqual([]);
    expect(l.lire([], 0.2, [0.9, 0.2, 0, 0])).toEqual(['right']);
    expect(l.lire([], 0.3, [0, 0, 0, 0])).toEqual([]);
    expect(l.lire([], 0.4, [-0.2, -0.8, 0, 0])).toEqual(['up']);
  });

  it('ce qui est enfoncé au branchement est ignoré jusqu\'au relâchement', () => {
    const r = new PadReader();
    const out: PadAction[] = [];
    const tenu = pad([0, 15]);
    r.lire(tenu.buttons, tenu.axes, 0, out);
    expect(out).toEqual([]);
    r.lire(tenu.buttons, tenu.axes, 0.1, out);
    expect(out).toEqual([]);
    const lache = pad();
    r.lire(lache.buttons, lache.axes, 0.2, out);
    r.lire(tenu.buttons, tenu.axes, 0.3, out);
    expect(out).toEqual(['ok', 'right']);
    r.reset();
    r.lire(tenu.buttons, tenu.axes, 0.4, out);
    expect(out).toEqual([]);
  });

  it('manette incomplète (boutons ou axes manquants) : pas d\'erreur', () => {
    const r = new PadReader();
    const out: PadAction[] = [];
    r.lire([], [], 0, out);
    r.lire([{ pressed: true }], [], 0.1, out);
    expect(out).toEqual(['ok']);
    expect(directionTenue([], [])).toBe(-1);
  });

  it('n\'alloue pas de nouveau tableau : les actions sont écrites dans celui fourni', () => {
    const r = new PadReader();
    const out: PadAction[] = ['menu'];
    const p = pad();
    r.lire(p.buttons, p.axes, 0, out);
    expect(out.length).toBe(0);
  });
});

describe('voisin', () => {
  // Trois boutons en ligne, puis un quatrième sous le deuxième.
  const c = [{ x: 0, y: 0 }, { x: 100, y: 0 }, { x: 200, y: 0 }, { x: 100, y: 80 }];
  it('va au plus proche dans la direction demandée', () => {
    expect(voisin(c, 0, 'right')).toBe(1);
    expect(voisin(c, 1, 'right')).toBe(2);
    expect(voisin(c, 2, 'left')).toBe(1);
    expect(voisin(c, 1, 'down')).toBe(3);
    expect(voisin(c, 3, 'up')).toBe(1);
  });
  it('préfère rester sur la même ligne', () => {
    expect(voisin(c, 3, 'right')).toBe(2);
    expect(voisin(c, 0, 'down')).toBe(3);
  });
  it('rien dans cette direction : -1 ; aucun bouton choisi : le premier', () => {
    expect(voisin(c, 0, 'left')).toBe(-1);
    expect(voisin(c, 0, 'up')).toBe(-1);
    expect(voisin(c, -1, 'down')).toBe(0);
    expect(voisin([], -1, 'down')).toBe(-1);
  });
});
