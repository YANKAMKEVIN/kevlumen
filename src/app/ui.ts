/** Écrans (titre, niveaux, victoire, notice) et boutons. L'habillage est dans src/habillage (CSS). */
import { CHAPTERS, LEVELS } from '../engine/levels';
import { maxUnlocked, nextUnfinished, totals } from '../engine/progress';
import { cv } from '../view/canvas';
import { frameHooks } from '../view/frame';
import { fx } from '../view/fx';
import { drawPiece } from '../view/pieces';
import { etat } from '../view/state';
import { VERSION } from '../version';
import { Snd } from './audio';
import { $ } from './dom';
import { hintText, layout, loadLevel, recordCurrentWin, resetLevel, showHint, uiHooks, undo } from './game';
import { persist, save } from './store';

type Screen = 'title' | 'select' | 'win' | 'help';
const SCREENS: Screen[] = ['title', 'select', 'win', 'help'];
const ROMAN = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII'];
const WIN_TITLES = ['Lumière rétablie', 'Magnifique', 'Tout s’illumine', 'Parfait', 'Éblouissant'];
/** Délai entre la victoire et l'écran de victoire (on laisse briller les cristaux). */
export const WIN_SCREEN_DELAY = 1700;

/** Élément qui reçoit le focus à l'ouverture d'un écran (clavier, lecteurs d'écran). */
function focusTarget(id: Screen): HTMLElement | null {
  switch (id) {
    case 'title': return $('bPlay');
    case 'select': return document.querySelector<HTMLElement>('#chaps .lb.cur') ?? document.querySelector<HTMLElement>('#chaps .lb:not(:disabled)');
    case 'win': return $('bNext').style.display === 'none' ? $('bWinMenu') : $('bNext');
    case 'help': return $('helpCard');
    default: return null;
  }
}

function show(id: Screen | null): void {
  for (const s of SCREENS) {
    const el = $(s);
    const hidden = s !== id;
    el.classList.toggle('hide', hidden);
    el.setAttribute('aria-hidden', String(hidden));
    el.toggleAttribute('inert', hidden);
  }
  // un écran ouvert pendant la partie : la barre du haut et le plateau ne prennent plus le focus
  $('hud').toggleAttribute('inert', id !== null);
  cv.tabIndex = id === null ? 0 : -1;
  const f = id ? focusTarget(id) : (etat.mode === 'play' ? cv : null);
  f?.focus({ preventScroll: id !== 'select' });
}

/** Écran ouvert par-dessus le plateau (titre, niveaux, victoire, aide), ou null. */
export function ecranOuvert(): Screen | null {
  return SCREENS.find(s => !$(s).classList.contains('hide')) ?? null;
}

/** Échap ferme l'écran ouvert (aide, niveaux, victoire) comme son bouton de retour. */
function onScreenKey(e: KeyboardEvent): void {
  if (e.key !== 'Escape') return;
  const open = SCREENS.find(s => !$(s).classList.contains('hide'));
  const btn = open === 'help' ? 'bHelpOk' : open === 'select' ? 'bSelBack' : open === 'win' ? 'bWinMenu' : null;
  if (btn) { e.preventDefault(); $(btn).click(); }
}

/** Effets réduits : le réglage du joueur, sinon celui du système. */
function applyFx(): void {
  const sys = typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;
  fx.reduced = save.settings.reducedFx ?? sys;
  document.documentElement.classList.toggle('calm', fx.reduced);
  const b = $('bFx');
  b.setAttribute('aria-checked', String(fx.reduced));
  $('fxState').textContent = fx.reduced ? 'oui' : 'non';
}

export function startLevel(i: number): void {
  etat.mode = 'play';
  $('hud').style.display = 'flex';
  etat.lastOkSet = new Set(); etat.lastDarkSet = new Set(); etat.crysOrder = 0;
  loadLevel(i);
  show(null);
}

const LOCK_SVG = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">'
  + '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/></svg>';

/** « 1 raie », « 2 raies » : les étoiles d'un niveau sont les raies du spectre qu'il a allumées. */
const compte = (n: number, mot: string): string => `${n} ${mot}${n > 1 ? 's' : ''}`;
/** Les trois raies d'un niveau (rouge, jaune, bleu), allumées jusqu'à `n`. */
const raies = (n: number): string => [0, 1, 2].map(k => `<i${k < n ? ' class="on"' : ''}></i>`).join('');

function levelButton(i: number, unlocked: boolean, current: boolean): HTMLButtonElement {
  const bt = document.createElement('button');
  const st = save.done[i] || 0;
  bt.className = 'lb' + (st ? ' done' : '') + (current ? ' cur' : '');
  bt.style.setProperty('--k', String(i));
  if (!unlocked) {
    bt.disabled = true;
    bt.innerHTML = LOCK_SVG;
    bt.setAttribute('aria-label', `Niveau ${i + 1}, verrouillé`);
  } else {
    bt.innerHTML = `${i + 1}<span class="st" aria-hidden="true">${raies(st)}</span>`;
    bt.setAttribute('aria-label', `Niveau ${i + 1}, ${LEVELS[i].name}${st ? `, ${compte(st, 'raie')}` : ''}`);
    bt.title = LEVELS[i].name;
  }
  bt.onclick = () => { Snd.init(); startLevel(i); };
  return bt;
}

function openSelect(): void {
  etat.mode = 'title'; etat.puzzle = null; etat.tr = null;
  $('hud').style.display = 'none'; $('tip').textContent = '';
  const ch = $('chaps'); ch.innerHTML = '';
  const mu = maxUnlocked(save, LEVELS.length), nu = nextUnfinished(save, LEVELS.length);
  const { done, stars } = totals(save);
  $('selProg').textContent = `${done} / ${LEVELS.length} niveaux · ${compte(stars, 'raie')}`;
  CHAPTERS.forEach(([name, a, b], ci) => {
    const d = document.createElement('section'); d.className = 'chap';
    let chStars = 0;
    for (let i = a; i < b; i++) chStars += save.done[i] || 0;
    d.innerHTML = `<h3><span class="rom">${ROMAN[ci]}</span>${name}<small>${a + 1}–${b} · ${chStars}/${(b - a) * 3} raies</small></h3>`;
    const g = document.createElement('div'); g.className = 'lv';
    for (let i = a; i < b; i++) g.appendChild(levelButton(i, i <= mu, i === nu));
    d.appendChild(g); ch.appendChild(d);
  });
  show('select');
}

function onWin(): void {
  Snd.win();
  const stars = recordCurrentWin();
  const p = etat.puzzle;
  if (!p) return;
  const last = p.index === LEVELS.length - 1;
  setTimeout(() => {
    if (etat.puzzle !== p || etat.mode !== 'play') return;
    $('winT').textContent = last ? 'Lumière éternelle' : WIN_TITLES[p.index % WIN_TITLES.length];
    [...$('winS').children].forEach((e, k) => e.classList.toggle('on', k < stars));
    $('winS').setAttribute('aria-label', `${compte(stars, 'raie')} sur 3`);
    $('winI').textContent = `Niveau ${p.index + 1} · ${p.moves} coup${p.moves > 1 ? 's' : ''}`
      + (p.hintsUsed ? ` · ${p.hintsUsed} indice${p.hintsUsed > 1 ? 's' : ''}` : '')
      + (last ? ' — tu as terminé KevLumen !' : '');
    $('bNext').style.display = last ? 'none' : '';
    show('win');
  }, WIN_SCREEN_DELAY);
}

const SND_ON = '<path d="M11 5 6 9H3v6h3l5 4z"/><path d="M15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13"/>';
const SND_OFF = '<path d="M11 5 6 9H3v6h3l5 4z"/><path d="M22 9l-6 6M16 9l6 6"/>';
function updSnd(): void {
  $('sndIco').innerHTML = Snd.on ? SND_ON : SND_OFF;
  $('bSnd').setAttribute('aria-pressed', String(Snd.on));
}

function drawHelpIcons(): void {
  document.querySelectorAll<HTMLCanvasElement>('#help canvas').forEach(c => {
    const d = Math.min(devicePixelRatio || 1, 2);
    c.width = 52 * d; c.height = 52 * d;
    const x = c.getContext('2d') as CanvasRenderingContext2D;
    x.scale(d, d);
    const t = c.dataset.p || '';
    const g = { t, o: 0, c: t === 'src' ? 7 : t === 'crys' ? 3 : t === 'flt' ? 1 : undefined, d: 0, a: t === 'mir' || t === 'spl' ? -Math.PI / 4 : 0 };
    drawPiece(x, g, 26, 26, 46, { lit: 1, base: false, noGlow: true }, etat.T);
  });
}

/** Branche les boutons et les liaisons ; appelé une fois au démarrage. */
export function initUI(): void {
  $('bPlay').onclick = () => { Snd.init(); startLevel(nextUnfinished(save, LEVELS.length)); };
  $('bLevels').onclick = () => { Snd.init(); openSelect(); };
  $('bHelp').onclick = () => { Snd.init(); show('help'); drawHelpIcons(); };
  $('bHelpOk').onclick = () => { if (etat.mode === 'play') show(null); else show('title'); };
  $('bSelBack').onclick = () => show('title');
  $('bFx').onclick = () => { save.settings.reducedFx = !fx.reduced; persist(); applyFx(); };
  window.addEventListener('keydown', onScreenKey);
  applyFx();
  $('bMenu').onclick = () => openSelect();
  $('bUndo').onclick = () => undo();
  $('bReset').onclick = () => resetLevel();
  $('bHint').onclick = () => showHint();
  $('bSnd').onclick = () => { Snd.init(); Snd.toggle(); updSnd(); };
  $('bNext').onclick = () => startLevel(Math.min(LEVELS.length - 1, etat.li + 1));
  $('bWinMenu').onclick = () => openSelect();
  updSnd();
  $('ver').textContent = 'v' + VERSION;
  show('title');
  frameHooks.onWin = onWin;
  frameHooks.crystal = n => Snd.crystal(n);
  frameHooks.dark = () => Snd.dark();
  uiHooks.levelLoaded = p => {
    $('lvNum').textContent = 'Niveau ' + (p.index + 1);
    $('lvName').textContent = p.level.name;
    const tip = $('tip'); tip.textContent = hintText(); tip.style.opacity = '1';
    etat.intro = `Niveau ${p.index + 1}, ${p.level.name}. ${tip.textContent}`;
    $('sr').textContent = etat.intro;
    layout();
  };
}
