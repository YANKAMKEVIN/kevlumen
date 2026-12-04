/** Fond : visuel peint du chapitre (s'il est chargé) ou table optique nue, rendu une fois hors écran. */
import { CHAPTERS } from '../engine/levels';
import { art, CHAPTER_ART } from '../app/art';
import { BANC } from './theme';

const bgCv = document.createElement('canvas');
/** Chapitre dont le fond est dessiné (-1 : fond procédural, -2 : rien encore). */
let bgChapter = -2;
let bgW = 0, bgH = 0;

/** Chapitre d'un niveau (0 avant le premier niveau). */
export function chapterOf(level: number): number {
  const i = CHAPTERS.findIndex(c => level >= c[1] && level < c[2]);
  return i < 0 ? 0 : i;
}

/** Chapitre dont le fond devrait être affiché (-1 si son visuel n'est pas encore chargé). */
function wanted(level: number): number {
  const ch = chapterOf(level);
  return art(CHAPTER_ART[ch]) ? ch : -1;
}

function paintArt(b: CanvasRenderingContext2D, im: HTMLImageElement, w: number, h: number): void {
  const sc = Math.max(w / im.width, h / im.height), iw = im.width * sc, ih = im.height * sc;
  b.drawImage(im, (w - iw) / 2, (h - ih) / 2, iw, ih);
  const v = b.createRadialGradient(w / 2, h / 2, Math.min(w, h) * .25, w / 2, h / 2, Math.max(w, h) * .8);
  // la peinture reste au fond de la salle : le banc noir mat passe devant
  v.addColorStop(0, 'rgba(11,11,13,.45)'); v.addColorStop(1, 'rgba(11,11,13,.7)');
  b.fillStyle = v; b.fillRect(0, 0, w, h);
}

/** Sans peinture : la table optique nue, noire et mate, percée d'un trou tous les 24 px. */
function paintProcedural(b: CanvasRenderingContext2D, w: number, h: number, dpr: number): void {
  b.fillStyle = BANC.noir; b.fillRect(0, 0, w, h);
  b.fillStyle = 'rgba(255,255,255,.1)';
  const pas = 24 * dpr, t = Math.max(1, Math.round(1.5 * dpr));
  for (let y = pas / 2; y < h; y += pas) for (let x = pas / 2; x < w; x += pas) b.fillRect(Math.round(x), Math.round(y), t, t);
}

/** Redessine le fond hors écran (taille en pixels physiques). */
export function makeBg(w: number, h: number, dpr: number, level: number): void {
  bgCv.width = w; bgCv.height = h; bgW = w; bgH = h;
  const b = bgCv.getContext('2d') as CanvasRenderingContext2D;
  const ch = chapterOf(level), im = art(CHAPTER_ART[ch]);
  bgChapter = im ? ch : -1;
  if (im) paintArt(b, im, w, h); else paintProcedural(b, w, h, dpr);
}

/** Dessine le fond, en le refaisant si le chapitre ou la taille a changé. */
export function drawBg(c: CanvasRenderingContext2D, w: number, h: number, dpr: number, vw: number, vh: number, level: number): void {
  if (bgChapter !== wanted(level) || bgW !== w || bgH !== h) makeBg(w, h, dpr, level);
  c.drawImage(bgCv, 0, 0, vw, vh);
}
