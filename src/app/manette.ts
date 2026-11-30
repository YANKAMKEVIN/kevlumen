/**
 * Jouer à la manette : les actions lues par PadReader (view/pad.ts) deviennent les mêmes gestes
 * qu'au clavier. Sur le plateau : curseur, poser, tourner, reprendre, indice, annuler ; dans les
 * écrans : la croix passe d'un bouton à l'autre, A appuie, B ferme (comme Échap).
 * La manette n'est lue qu'une fois branchée (aucun coût sinon) et seulement quand la boucle
 * d'affichage tourne (onglet visible).
 */
import { PadReader, voisin, type Centre, type PadAction } from '../view/pad';
import { etat } from '../view/state';
import { $ } from './dom';
import { cyclePiece, modeClavier } from './keyboard';

const KEYS: Partial<Record<PadAction, string>> = {
  up: 'ArrowUp', down: 'ArrowDown', left: 'ArrowLeft', right: 'ArrowRight',
  ok: 'Enter', back: 'Escape', remove: 'Delete', hint: 'h',
};

const lecteur = new PadReader();
const actions: PadAction[] = [];
let branchees = 0;
let actif = -1;

/** Envoie une touche au jeu, comme si elle venait du clavier (même chemin, mêmes annonces). */
function touche(key: string, ctrl = false): void {
  const cible = document.activeElement ?? document.body;
  cible.dispatchEvent(new KeyboardEvent('keydown', { key, ctrlKey: ctrl, bubbles: true, cancelable: true }));
}

/** Boutons atteignables de l'écran ouvert. */
function boutons(ecran: HTMLElement): HTMLElement[] {
  return [...ecran.querySelectorAll<HTMLElement>('button:not(:disabled)')].filter(b => b.offsetParent !== null);
}

function dansEcran(ecran: HTMLElement, a: PadAction): void {
  const focus = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  if (a === 'up' || a === 'down' || a === 'left' || a === 'right') {
    const bs = boutons(ecran);
    const centres: Centre[] = bs.map(b => { const r = b.getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2 }; });
    const n = voisin(centres, focus ? bs.indexOf(focus) : -1, a);
    if (n >= 0) bs[n].focus();
    return;
  }
  if (a === 'ok') {
    if (focus instanceof HTMLButtonElement && ecran.contains(focus)) focus.click();
    else boutons(ecran)[0]?.focus();
    return;
  }
  if (a === 'back' || a === 'menu') touche('Escape');
}

function surPlateau(a: PadAction): void {
  const focus = document.activeElement;
  if (a === 'ok' && focus instanceof HTMLButtonElement && $('hud').contains(focus)) { focus.click(); return; }
  if (a === 'prev' || a === 'next') { cyclePiece(a === 'next' ? 1 : -1); return; }
  if (a === 'undo') { touche('z', true); return; }
  if (a === 'menu') { $('bMenu').click(); return; }
  const key = KEYS[a];
  if (key) touche(key);
}

function agir(a: PadAction): void {
  modeClavier();
  const ecran = document.querySelector<HTMLElement>('.scr:not(.hide)');
  if (ecran) dansEcran(ecran, a);
  else if (etat.mode === 'play') surPlateau(a);
}

/** Lit la manette ; appelé à chaque image par la boucle d'affichage. */
export function pollManette(): void {
  if (!branchees) return;
  const pads = navigator.getGamepads();
  let pad: Gamepad | null = null;
  if (actif >= 0) pad = pads[actif] ?? null;
  if (!pad) {
    for (const p of pads) if (p && p.connected) { pad = p; break; }
    if (!pad) return;
    actif = pad.index; lecteur.reset();
  }
  lecteur.lire(pad.buttons, pad.axes, etat.T, actions);
  for (let k = 0; k < actions.length; k++) agir(actions[k]);
}

/** Branche la manette ; appelé une fois au démarrage. */
export function initManette(): void {
  if (typeof navigator.getGamepads !== 'function') return;
  window.addEventListener('gamepadconnected', () => { branchees++; });
  window.addEventListener('gamepaddisconnected', e => {
    branchees = Math.max(0, branchees - 1);
    if (e.gamepad.index === actif) { actif = -1; lecteur.reset(); }
  });
}
