/**
 * Jeu complet au clavier : flèches pour déplacer un curseur sur le plateau, 1 à 9 pour prendre
 * une pièce de la réserve, Entrée ou Espace pour la poser ou pour tourner la pièce visée,
 * Suppr ou Retour arrière pour rendre une pièce à la réserve, Échap pour lâcher, H pour un
 * indice, R pour recommencer, Ctrl+Z pour annuler. Chaque action est annoncée aux lecteurs
 * d'écran (zone #sr).
 */
import { isRotatable } from '../engine/puzzle';
import { trace } from '../engine/sim';
import { cv } from '../view/canvas';
import { cellPos, describeCell, moveCursor, pieceName } from '../view/describe';
import { burstAt } from '../view/frame';
import { etat, showTrace } from '../view/state';
import { Snd } from './audio';
import { $ } from './dom';
import { resetLevel, showHint, undo } from './game';

const MODIFIERS = new Set(['Shift', 'Control', 'Alt', 'Meta', 'AltGraph', 'CapsLock']);

const ARROWS: Record<string, [number, number]> = {
  ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1],
};

/** Annonce un texte aux lecteurs d'écran. */
export function announce(msg: string): void {
  $('sr').textContent = msg.charAt(0).toUpperCase() + msg.slice(1);
}

/** Un écran (victoire, niveaux, aide…) recouvre-t-il le plateau ? */
const screenOpen = (): boolean => document.querySelector('.scr:not(.hide)') !== null;

/** Rayons affichés : ceux du plateau, ou l'aperçu avec la pièce choisie posée sous le curseur. */
function preview(): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p) return;
  const tp = kb.held >= 0 ? p.tray[kb.held] : undefined;
  if (!kb.on || !tp || kb.cell < 0 || p.grid[kb.cell]) { showTrace(p.trace); return; }
  if (tp.t === 'pri') { const dir = p.incomingDir(kb.cell); etat.kbO = dir >= 0 ? dir : 0; } else etat.kbO = 0;
  const g2 = p.grid.slice();
  g2[kb.cell] = { t: tp.t, o: etat.kbO, c: tp.c };
  showTrace(trace(p.level, g2));
}

/** Affiche le curseur du clavier (au centre du plateau la première fois). */
export function showCursor(): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p || kb.on) return;
  kb.on = true;
  if (kb.cell < 0 || kb.cell >= p.grid.length) kb.cell = moveCursor(-1, p.level.w, p.level.h, 0, 0);
  // au début d'un niveau, la présentation du niveau est lue avant la case
  announce(`${etat.intro ? etat.intro + ' ' : ''}${describeCell(p.grid[kb.cell], kb.cell, p.level.w, p.trace)}`);
  etat.intro = '';
}

/** Cache le curseur et lâche la pièce choisie (on joue à la souris ou au doigt). */
export function hideCursor(): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!kb.on && kb.held < 0) return;
  kb.on = false; kb.held = -1;
  if (p) showTrace(p.trace);
}

function choose(slot: number): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p) return;
  showCursor();
  const tp = p.tray[slot];
  if (!tp) { announce(`Pas de pile ${slot + 1} dans la réserve.`); return; }
  if (tp.n <= 0) { announce(`Plus de ${pieceName(tp.t, tp.c)} dans la réserve.`); return; }
  kb.held = kb.held === slot ? -1 : slot;
  if (kb.held >= 0) Snd.pick();
  announce(kb.held >= 0 ? `${pieceName(tp.t, tp.c)} en main (${tp.n} en réserve). Entrée pour le poser.` : 'Pièce lâchée.');
  preview();
}

/**
 * Pièce suivante (dir = 1) ou précédente (-1) de la réserve, parmi celles qui restent
 * (manette : LB / RB). Garde la pièce en main s'il n'y en a qu'une sorte.
 */
export function cyclePiece(dir: 1 | -1): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p || p.won || screenOpen()) return;
  const n = p.tray.length;
  for (let k = 1; k <= n; k++) {
    const s = (((kb.held < 0 ? (dir > 0 ? -1 : 0) : kb.held) + dir * k) % n + n) % n;
    if (p.tray[s].n > 0) { if (s !== kb.held) choose(s); else showCursor(); return; }
  }
  showCursor();
  announce('La réserve est vide.');
}

function act(): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p) return;
  if (!kb.on) { showCursor(); return; }
  const i = kb.cell, g = p.grid[i], w = p.level.w;
  const tp = kb.held >= 0 ? p.tray[kb.held] : undefined;
  if (tp && !g) {
    const proto = { t: tp.t, c: tp.c };
    if (p.place(proto, etat.kbO, i, kb.held)) {
      kb.held = -1;
      Snd.place(); burstAt(i, proto.c || 7, 8);
      showTrace(p.trace);
      announce(`${pieceName(proto.t, proto.c)} posé, ${cellPos(i, w)}.`);
    }
    return;
  }
  if (tp) { announce('Case occupée : choisis une case vide.'); return; }
  if (!g) {
    const free = p.tray.filter(t => t.n > 0);
    if (free.length === 1) { choose(p.tray.indexOf(free[0])); return; }
    announce(free.length ? `Case vide. Prends une pièce avec les touches 1 à ${p.tray.length}.` : 'Case vide. La réserve est vide.');
    return;
  }
  if (g.fixed && !g.rot) { announce(describeCell(g, i, w, p.trace)); return; }
  if (!isRotatable(g.t)) { p.rotateAt(i); announce(`${pieceName(g.t, g.c)} : cette pièce ne tourne pas.`); return; }
  p.rotateAt(i);
  announce(describeCell(p.grid[i], i, w, p.trace));
}

function remove(): void {
  const p = etat.puzzle, kb = etat.kb;
  if (!p || !kb.on) return;
  const g = p.grid[kb.cell];
  if (!g || g.fixed) { announce('Rien à reprendre ici.'); return; }
  if (!p.pickUp(kb.cell)) return;
  p.returnPiece({ t: g.t, c: g.c });
  Snd.back();
  showTrace(p.trace);
  announce(`${pieceName(g.t, g.c)} rendu à la réserve.`);
}

/**
 * Dernière façon de jouer : clavier (true) ou souris/doigt (false). Le curseur du clavier ne
 * s'affiche à l'arrivée du focus sur le plateau que si le joueur vient du clavier : `:focus-visible`
 * seul ne suffit pas, il reste vrai quand on clique « Allumer » ou « Niveau suivant » (le focus y
 * avait été mis par le jeu), et le curseur apparaissait alors sous la souris ou le doigt.
 */
let viaClavier = false;
export const joueAuClavier = (): boolean => viaClavier;
/** La manette joue comme le clavier (curseur sur le plateau). */
export function modeClavier(): void { viaClavier = true; }

/** Touches du jeu (le plateau doit être visible). */
export function onKey(e: KeyboardEvent): void {
  const p = etat.puzzle, kb = etat.kb;
  if (etat.mode !== 'play' || !p || screenOpen()) return;
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') { e.preventDefault(); undo(); return; }
  if (e.ctrlKey || e.metaKey || e.altKey) return;
  const target = e.target instanceof Element ? e.target : null;
  // Entrée et Espace sur un bouton de la barre du haut : le bouton s'en occupe
  if ((e.key === 'Enter' || e.key === ' ') && target?.closest('button')) return;
  const arrow = ARROWS[e.key];
  // Touche maintenue : seules les flèches se répètent. Sinon Entrée gardée enfoncée posait la
  // pièce puis la faisait tourner, et l'Entrée qui valide « Niveau suivant » arrivait sur le plateau.
  if (e.repeat && !arrow) { if (e.key === 'Enter' || e.key === ' ' || e.key.length === 1) e.preventDefault(); return; }
  if (arrow) {
    e.preventDefault();
    if (p.won) return;
    if (!kb.on) { showCursor(); preview(); return; }
    const n = moveCursor(kb.cell, p.level.w, p.level.h, arrow[0], arrow[1]);
    if (n === kb.cell) return;
    kb.cell = n;
    preview();
    announce(describeCell(p.grid[n], n, p.level.w, p.trace));
    return;
  }
  if (p.won) return;
  const k = e.key.toLowerCase();
  if (k >= '1' && k <= '9' && k.length === 1) { e.preventDefault(); choose(+k - 1); return; }
  switch (k) {
    case 'enter': case ' ': e.preventDefault(); act(); return;
    case 'delete': case 'backspace': e.preventDefault(); remove(); return;
    case 'escape':
      if (kb.held >= 0) { kb.held = -1; preview(); announce('Pièce lâchée.'); } else if (kb.on) hideCursor();
      return;
    case 'h': showHint(); announce('Indice affiché sur le plateau.'); return;
    case 'r': resetLevel(); return;
    default:
  }
}

/** Branche le clavier ; appelé une fois au démarrage. */
export function initKeyboard(): void {
  window.addEventListener('keydown', e => { if (!MODIFIERS.has(e.key)) viaClavier = true; }, true);
  window.addEventListener('pointerdown', () => { viaClavier = false; }, true);
  window.addEventListener('keydown', onKey);
  // arrivée sur le plateau au clavier (Tab, ou Entrée sur « Allumer ») : le curseur apparaît (pas après un clic)
  cv.addEventListener('focus', () => {
    if (etat.mode === 'play' && !screenOpen() && viaClavier && cv.matches(':focus-visible')) { showCursor(); preview(); }
  });
}
