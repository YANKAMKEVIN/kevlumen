/** Point d'entrée : démarrage, boucle d'affichage, pause quand l'onglet est caché. */
// Polices embarquées (sous-ensemble latin) : le jeu s'affiche pareil hors ligne, dans l'appli comme dans
// le navigateur, sans requête vers un service tiers. Outfit (texte, SIL OFL) vient de @fontsource ;
// Syncopate (titres, Apache 2.0) est dans src/assets/fonts avec sa licence, déclarée dans banc.css.
import '@fontsource/outfit/latin-400.css';
import '@fontsource/outfit/latin-500.css';
import '@fontsource/outfit/latin-600.css';
import './style.css';
import './habillage/banc.css';
import './habillage/titre.css';
import './habillage/menus.css';
import './habillage/hud.css';
import { Snd } from './app/audio';
import { loadArt } from './app/art';
import { resize } from './app/game';
import { initInput } from './app/input';
import { initKeyboard } from './app/keyboard';
import { initManette, pollManette } from './app/manette';
import { ecranOuvert, initUI, startLevel } from './app/ui';
import { $ } from './app/dom';
import { initNatif } from './native/natif';
import { LEVELS } from './engine/levels';
import { isWin, trace } from './engine/sim';
import { frameHooks, isLooping, startLoop, stopLoop } from './view/frame';
import { fx } from './view/fx';
import { particleCount } from './view/particles';
import { etat } from './view/state';

initUI();
initInput();
initKeyboard();
initManette();
window.addEventListener('resize', resize);
/** Arrière-plan (onglet caché, appli Android derrière) : son coupé, plus aucune image. */
function veille(cachee: boolean): void {
  Snd.setHidden(cachee);
  if (cachee) stopLoop(); else startLoop();
}
document.addEventListener('visibilitychange', () => veille(document.hidden));
// Appli Android : bouton retour (comme Échap ou le bouton de retour de l'écran) et arrière-plan.
initNatif({
  etatRetour: () => ({ ecran: ecranOuvert(), enJeu: etat.mode === 'play' }),
  retour: a => $(a).click(),
  veille,
});
frameHooks.avant = pollManette;
resize();
startLoop();

declare global {
  interface Window {
    __klArt?: number;
    __kl: unknown;
    __trayKeys: () => string[];
  }
}

// Fonds peints : le fond est refait dès qu'ils sont là (voir drawBg).
void loadArt().then(n => { window.__klArt = n; });

// Accès pour les tests de bout en bout (tests/e2e).
window.__kl = {
  get grid() { return etat.puzzle?.grid ?? []; },
  get L() { return etat.puzzle?.level ?? null; },
  get tr() { return etat.tr; },
  get won() { return etat.puzzle?.won ?? false; },
  get lay() { return etat.lay; },
  get T() { return etat.T; },
  get looping() { return isLooping(); },
  get particles() { return particleCount(); },
  get DPR() { return etat.DPR; },
  get kb() { return etat.kb; },
  get trayCounts() { return (etat.puzzle?.tray ?? []).map(t => t.n); },
  get fx() { return fx.reduced; },
  startLevel, LEVELS, trace, isWin,
};
window.__trayKeys = () => (etat.puzzle?.tray ?? []).map(t => t.k);
