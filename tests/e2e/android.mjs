/**
 * Parcours complet de l'appli Android de KevLumen sur un vrai Android (émulateur de la CI ou
 * téléphone branché en USB) : installation, démarrage, polices embarquées, pont natif, aide et
 * liste des niveaux au doigt, premier niveau résolu au doigt (pièces glissées, touchers pour
 * tourner), bouton retour (aide, niveaux, plateau, victoire, titre), arrière-plan, paysage,
 * cadence d'images, puis sortie de l'appli.
 *
 * Lancer : npm run mobile:test -- [chemin/vers/app.apk]
 * (APK de debug par défaut : il autorise l'inspection de la WebView par adb)
 */
import { spawn } from 'node:child_process';
import { createWriteStream, mkdirSync, readFileSync } from 'node:fs';
import { back, check, diag, finish, homeAndBack, inForeground, launch, measureFps, MIN_FPS, OUT, rotate, screenPoint, sh, shot, sleep, tapOn, until, VERSION } from './android-kit.mjs';

const APK = process.argv[2] || 'android/app/build/outputs/apk/debug/app-debug.apk';

// Prédicats exécutés dans la page : ils ne dépendent que de leur argument.
/** Écran `id` ouvert ('' : le plateau seul, en partie). */
const ecran = (id) => {
  const ouvert = ['title', 'select', 'win', 'help'].find((s) => !document.getElementById(s).classList.contains('hide')) ?? '';
  return ouvert === id && (id !== '' || !!window.__kl.L);
};

/** Toucher, puis attente du résultat ; sur l'émulateur lent un toucher se perd parfois : on réessaie. */
async function toucherVers(page, sel, libelle, fn, arg = null) {
  for (let essai = 1; essai <= 3; essai++) {
    if (await page.evaluate((s) => !!document.querySelector(s), sel)) await tapOn(page, sel);
    if (await page.waitForFunction(fn, arg, { timeout: 8000 }).then(() => true, () => false)) return check(true, libelle);
    console.log(`      essai ${essai} : ${libelle} pas encore là`);
  }
  await diag(libelle);
  return check(false, libelle);
}

/** Bouton retour, puis attente de l'état attendu. */
async function retourVers(page, libelle, fn, arg = null) {
  await back();
  if (await until(page, libelle, fn, 8000, arg)) check(true, libelle);
  else await diag(libelle);
}

/** Point de l'écran (pixels Android) du centre de la case (x, y) du plateau, décalé de `dy` cases. */
async function caseEcran(page, x, y, dy = 0) {
  const p = await page.evaluate(([x, y, dy]) => { const l = window.__kl.lay; return { x: l.ox + (x + 0.5) * l.cs, y: l.oy + (y + 0.5 + dy) * l.cs }; }, [x, y, dy]);
  return screenPoint(page, p.x, p.y);
}

/** Glisse une pièce de la réserve vers une case, doigt posé, pas à pas, puis levé. */
async function glisser(page, cle, x, y) {
  const slot = await page.evaluate((k) => { const i = window.__trayKeys().indexOf(k); return i < 0 ? null : window.__kl.lay.slots[i]; }, cle);
  if (!slot) return false;
  const a = await screenPoint(page, slot.x, slot.y);
  // Au doigt, la pièce tenue flotte 0,7 case au-dessus du doigt (TOUCH_LIFT, src/app/input.ts) : on lâche en dessous.
  const b = await caseEcran(page, x, y, 0.7);
  console.log(`      glisser ${cle} de ${a.x},${a.y} à ${b.x},${b.y} px`);
  const pas = Array.from({ length: 12 }, (_, i) => `input motionevent MOVE ${Math.round(a.x + ((b.x - a.x) * (i + 1)) / 12)} ${Math.round(a.y + ((b.y - a.y) * (i + 1)) / 12)}`);
  await sh([`input motionevent DOWN ${a.x} ${a.y}`, ...pas, 'sleep 0.3', `input motionevent UP ${b.x} ${b.y}`].join('; '));
  return true;
}

const orientation = (page, x, y) => page.evaluate(([x, y]) => { const g = window.__kl.grid[y * window.__kl.L.w + x]; return g ? { t: g.t, o: g.o } : null; }, [x, y]);

/** Résout le niveau affiché au doigt, d'après la solution du niveau. */
async function resoudre(page) {
  const { sol, solRot } = await page.evaluate(() => ({ sol: window.__kl.L.sol, solRot: window.__kl.L.solRot || [] }));
  for (const s of sol) {
    const cle = s.t === 'flt' ? 'flt' + s.c : s.t;
    for (let essai = 1; essai <= 3 && !(await orientation(page, s.x, s.y)); essai++) {
      await glisser(page, cle, s.x, s.y);
      await until(page, `pièce ${cle} posée en ${s.x},${s.y}`, ([x, y]) => !!window.__kl.grid[y * window.__kl.L.w + x], 5000, [s.x, s.y]);
    }
    check(!!(await orientation(page, s.x, s.y)), `pièce ${cle} posée au doigt en ${s.x},${s.y}`);
    await tourner(page, s);
  }
  for (const s of solRot) await tourner(page, s);
}

/** Touche la pièce jusqu'à la bonne orientation. */
async function tourner(page, s) {
  if (s.t === 'flt' || s.o === undefined) return;
  for (let i = 0; i < 6; i++) {
    const g = await orientation(page, s.x, s.y);
    if (!g || g.o === s.o) return;
    const p = await caseEcran(page, s.x, s.y);
    await sh(`input tap ${p.x} ${p.y}`);
    await page.waitForFunction(([x, y, o]) => window.__kl.grid[y * window.__kl.L.w + x]?.o !== o, [s.x, s.y, g.o], { timeout: 4000 }).catch(() => {});
  }
}

// Journal d'Android en continu dans un fichier : il reste lisible même si l'émulateur s'arrête net.
mkdirSync(OUT, { recursive: true });
const journal = createWriteStream(`${OUT}/logcat-continu.txt`);
const logcat = spawn('adb', ['logcat', '-v', 'time'], { stdio: ['ignore', 'pipe', 'ignore'] });
logcat.stdout.pipe(journal);
const finJournal = () => {
  logcat.kill();
  const lignes = readFileSync(`${OUT}/logcat-continu.txt`, 'utf8').split('\n');
  const utiles = lignes.filter((l) => /chromium|WebView|renderer|lowmem|lmkd|kill|crash|SIGSEGV|OOM|ActivityManager|Capacitor|AndroidRuntime|DEBUG|libc|GL/i.test(l));
  console.log(`      journal continu (${lignes.length} lignes), dernières lignes utiles :\n${utiles.slice(-60).map((l) => '      | ' + l.trim()).join('\n')}`);
};

let error = null;
try {
  const t0 = Date.now();
  const page = await launch(APK);
  await until(page, 'le jeu démarre', () => !!window.__kl && !document.getElementById('title').classList.contains('hide'), 120000);
  check(true, `appli ouverte et écran titre affiché en ${((Date.now() - t0) / 1000).toFixed(1)} s`);
  // Charge les polices depuis les fichiers de l'appli (elles ne sont lues qu'à leur premier usage).
  await page.evaluate(() => Promise.all(['700 20px Syncopate', '400 20px Syncopate', '400 20px Outfit'].map((f) => document.fonts.load(f))).then(() => document.fonts.ready)).catch(() => {});
  check(
    await page.evaluate(() => ['Syncopate', 'Outfit'].every((n) => [...document.fonts].some((f) => f.family.replace(/"/g, '') === n && f.status === 'loaded'))),
    'polices embarquées chargées (hors ligne)',
  );
  check(await page.evaluate(() => window.Capacitor?.isNativePlatform() && document.documentElement.classList.contains('natif')), 'pont natif Capacitor actif');
  check((await sh('logcat -d -s Capacitor/Console:*')).includes(`KEVLUMEN natif prêt v${VERSION}`), `plugin App branché (journal : « natif prêt v${VERSION} »)`);
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), 'portrait : aucun débordement horizontal');
  await until(page, 'visuels peints chargés', () => window.__klArt !== undefined, 20000);
  await shot('1-titre');

  // Aide et liste des niveaux au doigt ; le retour ramène au titre.
  await toucherVers(page, '#bHelp', 'notice au toucher', ecran, 'help');
  await retourVers(page, "retour sur l'aide : titre", ecran, 'title');
  await toucherVers(page, '#bLevels', 'niveaux au toucher', ecran, 'select');
  await retourVers(page, 'retour sur les niveaux : titre', ecran, 'title');

  // Premier niveau.
  await toucherVers(page, '#bPlay', 'premier niveau au toucher (« Allumer »)', () => !!window.__kl.L && window.__kl.lay.slots.length > 0 && document.getElementById('title').classList.contains('hide'));
  await sleep(1500);
  await shot('2-niveau');
  const fps = await measureFps(page);
  check(fps >= MIN_FPS, `cadence sur le plateau : ${fps.toFixed(0)} images/s (minimum ${MIN_FPS} sur l'émulateur)`);

  // Arrière-plan (bouton accueil) : plus aucune image derrière, le plateau repart au retour.
  await homeAndBack();
  await sleep(1500);
  const repart = await page.evaluate(() => window.__kl.looping && !!window.__kl.L);
  if (!check(repart, `après un passage en arrière-plan : le plateau est là et s'anime (${repart})`)) await diag('après accueil');

  // Bouton retour sur le plateau : les niveaux (l'appli ne se ferme pas) ; on reprend le niveau.
  await retourVers(page, "retour sur le plateau : liste des niveaux (l'appli ne se ferme pas)", ecran, 'select');
  await toucherVers(page, '#chaps .lb.cur', 'niveau repris depuis la liste', ecran, '');
  await sleep(1000);

  // Le niveau résolu au doigt : écran de victoire.
  await resoudre(page);
  const gagne = await until(page, 'victoire', () => window.__kl.won && !document.getElementById('win').classList.contains('hide'), 15000);
  if (!check(gagne, 'premier niveau résolu au doigt : écran de victoire')) await diag('victoire');
  await shot('3-victoire');
  const enregistre = await page.evaluate(() => (localStorage.getItem('kevlumen.sauvegarde') || '').slice(0, 160));
  console.log(`      progression enregistrée : ${enregistre}`);

  // Retour sur la victoire : les niveaux ; encore : le titre.
  await retourVers(page, 'retour sur la victoire : liste des niveaux', ecran, 'select');
  await retourVers(page, 'retour sur les niveaux : titre', ecran, 'title');

  // Téléphone tourné à l'horizontale : l'appli suit, les boutons du titre restent entiers.
  await rotate(page, 1);
  const tenue = await page.evaluate(() => {
    const inside = (el) => { const b = el?.getBoundingClientRect(); return !!b && b.width > 0 && b.left >= -1 && b.right <= innerWidth + 1 && b.top >= -1 && b.bottom <= innerHeight + 1; };
    const btns = ['bPlay', 'bLevels', 'bHelp'].map((id) => document.getElementById(id));
    return { w: innerWidth, h: innerHeight, paysage: innerWidth > innerHeight, overflow: document.documentElement.scrollWidth > innerWidth + 1, boutons: btns.every(inside) };
  });
  check(tenue.paysage && !tenue.overflow && tenue.boutons, `paysage : titre entier à l'écran (${JSON.stringify(tenue)})`);
  await shot('4-paysage');
  await rotate(page, 0);

  // Retour depuis le titre : l'appli se ferme.
  await sleep(800);
  await back();
  await sleep(2500);
  if (!check(!(await inForeground()), "retour depuis le titre : l'appli se ferme")) await diag('retour au titre');
  logcat.kill();
} catch (err) {
  error = err;
  finJournal();
}
await finish(error);
