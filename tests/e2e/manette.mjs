// Manette et gestes interrompus, dans un vrai navigateur (Chromium).
// Une manette simulée (disposition standard) joue un niveau, passe d'un écran à l'autre et
// ferme les écrans ; puis les bugs corrigés en passe 4 : curseur du clavier affiché après un clic
// ou un toucher sur « Allumer », toucher interrompu par le système (pointercancel), touche maintenue.
// Lancer : npm run manette   (après npm run build)
import { chromium, devices } from 'playwright';
import { startServer } from './serveur.mjs';

const server = await startServer();
const URL = server.url;
const fails = [];
const check = (ok, msg) => { console.log(`${ok ? 'OK   ' : 'ÉCHEC'} ${msg}`); if (!ok) fails.push(msg); };
const focused = page => page.evaluate(() => document.activeElement?.id || document.activeElement?.className || '');
const kb = page => page.evaluate(() => ({ ...__kl.kb }));
const shown = (page, id) => page.waitForFunction(i => { const el = document.getElementById(i); return !el.classList.contains('hide') && getComputedStyle(el).opacity === '1'; }, id, { timeout: 8000 });
/** Deux images complètes : la boucle du jeu a lu au moins une fois l'état de la manette. */
const images = page => page.evaluate(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(() => requestAnimationFrame(r)))));

/** Manette simulée : navigator.getGamepads() renvoie une manette standard pilotée par window.__pad. */
function fausseManette() {
  const buttons = Array.from({ length: 17 }, () => ({ pressed: false, touched: false, value: 0 }));
  const gp = { id: 'Manette de test (STANDARD GAMEPAD)', index: 0, connected: true, mapping: 'standard', timestamp: 0, axes: [0, 0, 0, 0], buttons };
  window.__pad = gp;
  navigator.getGamepads = () => [gp, null, null, null];
  window.__brancher = () => { const e = new Event('gamepadconnected'); e.gamepad = gp; window.dispatchEvent(e); };
}
/** Appuie puis relâche un bouton de la manette ; attend que le jeu ait vu l'appui et le relâchement. */
async function bouton(page, i) {
  await page.evaluate(i => { __pad.buttons[i].pressed = true; }, i);
  await images(page);
  await page.evaluate(i => { __pad.buttons[i].pressed = false; }, i);
  await images(page);
}
const A = 0, B = 1, X = 2, Y = 3, RB = 5, SELECT = 8, START = 9, HAUT = 12, BAS = 13, GAUCHE = 14, DROITE = 15;

const browser = await chromium.launch();
try {
  // --- manette ---
  {
    const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    await ctx.addInitScript(fausseManette);
    const page = await ctx.newPage();
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
    await page.goto(URL);
    await shown(page, 'title');
    await page.evaluate(() => __brancher());
    await images(page);
    await bouton(page, BAS);
    check(await focused(page) === 'bLevels', 'écran titre : la croix passe de « Allumer » à « Niveaux »');
    await bouton(page, BAS);
    check(await focused(page) === 'bHelp', 'la croix descend jusqu\'à « Notice »');
    await bouton(page, A); await shown(page, 'help');
    check(await focused(page) === 'helpCard', 'A ouvre l\'aide');
    check((await page.locator('#help').innerText()).includes('À la manette'), 'l\'aide explique le jeu à la manette');
    await bouton(page, B); await shown(page, 'title');
    check(await focused(page) === 'bPlay', 'B ferme l\'aide (comme Échap)');
    await bouton(page, A);
    await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    check((await kb(page)).on, 'A sur « Allumer » : le niveau 1 s\'ouvre avec le curseur sur le plateau');

    // niveau 1 joué à la manette : viser, prendre (RB), poser (A), tourner (A)
    const L = await page.evaluate(() => ({ w: __kl.L.w, sol: __kl.L.sol }));
    const s = L.sol[0];
    for (let n = 0; n < 20; n++) {
      const c = (await kb(page)).cell, cx = c % L.w, cy = (c / L.w) | 0;
      if (cx === s.x && cy === s.y) break;
      await bouton(page, cx < s.x ? DROITE : cx > s.x ? GAUCHE : cy < s.y ? BAS : HAUT);
    }
    const k1 = await kb(page);
    check(k1.cell === s.y * L.w + s.x, 'la croix déplace le curseur case par case');
    await bouton(page, RB);
    check((await kb(page)).held === 0, 'RB prend la pièce de la réserve');
    await bouton(page, A);
    check(await page.evaluate(i => __kl.grid[i]?.t, k1.cell) === 'mir', 'A pose la pièce');
    await bouton(page, X);
    check(await page.evaluate(i => __kl.grid[i], k1.cell) === null && (await page.evaluate(() => __kl.trayCounts[0])) === 1, 'X reprend la pièce');
    await bouton(page, SELECT);
    check(await page.evaluate(i => __kl.grid[i]?.t, k1.cell) === 'mir', 'Select annule (la pièce revient)');
    for (let r = 0; r < 3 && await page.evaluate(i => __kl.grid[i]?.o, k1.cell) !== s.o; r++) await bouton(page, A);
    await page.waitForFunction(() => __kl.won, null, { timeout: 8000 }).catch(() => {});
    check(await page.evaluate(() => __kl.won), 'niveau 1 gagné à la manette');
    await shown(page, 'win');
    check(await focused(page) === 'bNext', 'écran de victoire : « Niveau suivant » choisi');
    await bouton(page, A);
    await page.waitForFunction(() => __kl.L === __kl.LEVELS[1]);
    await bouton(page, Y);
    check(await page.evaluate(() => document.querySelector('#sr').textContent.includes('Indice')), 'Y montre un indice');
    await bouton(page, START); await shown(page, 'select');
    check((await focused(page)).includes('lb'), 'Start ouvre la liste des niveaux (la partie est gardée)');
    const avant = await focused(page);
    await bouton(page, GAUCHE);
    const apres = await page.evaluate(() => document.activeElement?.textContent);
    check(apres?.startsWith('1') && (await focused(page)) !== avant, `la croix passe d'un niveau à l'autre (niveau ${apres?.charAt(0)})`);
    await bouton(page, A);
    await page.waitForFunction(() => __kl.L === __kl.LEVELS[0]);
    check(await page.evaluate(() => __kl.L === __kl.LEVELS[0]), 'A ouvre le niveau choisi');
    await bouton(page, START); await shown(page, 'select');
    await bouton(page, B); await shown(page, 'title');
    check(await focused(page) === 'bPlay', 'B revient au titre depuis la liste des niveaux');
    // garder A enfoncé sur « Allumer » n'appuie qu'une fois
    await page.evaluate(() => { __pad.buttons[0].pressed = true; });
    await page.waitForFunction(() => __kl.L !== null && document.getElementById('title').classList.contains('hide'));
    for (let n = 0; n < 15; n++) await images(page);
    const tenu = await page.evaluate(() => ({ moves: __kl.grid.filter(g => g && !g.fixed).length, held: __kl.kb.held }));
    await page.evaluate(() => { __pad.buttons[0].pressed = false; });
    check(tenu.moves === 0 && tenu.held === -1, 'A gardé enfoncé : « Allumer » une seule fois, rien ne se passe ensuite sur le plateau');
    check(errors.length === 0, `aucune erreur dans la console${errors.length ? ' : ' + errors.join(' | ') : ''}`);
    await ctx.close();
  }

  // --- bug : curseur du clavier affiché après un clic ou un toucher sur « Allumer » ---
  for (const [nom, opts] of [['ordinateur', { viewport: { width: 1280, height: 800 } }], ['Pixel 7', devices['Pixel 7']]]) {
    const ctx = await browser.newContext(opts);
    const page = await ctx.newPage();
    await page.goto(URL); await shown(page, 'title');
    if (opts.hasTouch) await page.tap('#bPlay'); else await page.click('#bPlay');
    await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    check(!(await kb(page)).on, `${nom} : « Allumer » à la ${opts.hasTouch ? 'main' : 'souris'}, pas de curseur du clavier sur le plateau`);
    await ctx.close();
  }
  {
    const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    const page = await ctx.newPage();
    await page.goto(URL); await shown(page, 'title');
    await page.click('#bLevels'); await shown(page, 'select');
    await page.keyboard.press('Enter');
    await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    check((await kb(page)).on, 'Entrée sur un niveau (après un clic) : le curseur du clavier apparaît');
    await ctx.close();
  }

  // --- bug : toucher interrompu par le système (pointercancel) ---
  {
    const ctx = await browser.newContext({ ...devices['Pixel 7'] });
    const page = await ctx.newPage();
    await page.goto(URL); await shown(page, 'title');
    await page.tap('#bPlay');
    await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    const cdp = await ctx.newCDPSession(page);
    const touch = (type, x, y) => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' || type === 'touchCancel' ? [] : [{ x, y }] });
    const lay = await page.evaluate(() => __kl.lay), w = await page.evaluate(() => __kl.L.w);
    const free = await page.evaluate(() => __kl.grid.findIndex((g, i) => !g && !__kl.L.sol.some(s => s.y * __kl.L.w + s.x === i)));
    const cx = lay.ox + ((free % w) + .5) * lay.cs, cy = lay.oy + (((free / w) | 0) + .5) * lay.cs;
    const s = lay.slots[0], lift = lay.cs * 0.7;
    await touch('touchStart', s.x, s.y);
    for (let k = 1; k <= 8; k++) await touch('touchMove', s.x + (cx - s.x) * k / 8, s.y + (cy + lift - s.y) * k / 8);
    await touch('touchEnd', cx, cy + lift);
    await page.waitForFunction(i => __kl.grid[i]?.t === 'mir', free);
    const etat0 = await page.evaluate(i => ({ o: __kl.grid[i].o, tray: __kl.trayCounts[0] }), free);
    await touch('touchStart', cx, cy); await touch('touchCancel', cx, cy);
    await images(page);
    check(await page.evaluate(i => __kl.grid[i]?.o, free) === etat0.o, 'toucher interrompu par le système : la pièce ne tourne pas');
    await touch('touchStart', cx, cy);
    for (let k = 1; k <= 6; k++) await touch('touchMove', cx - k * 25, cy);
    await touch('touchCancel', cx - 150, cy);
    await images(page);
    const apres = await page.evaluate(i => ({ g: __kl.grid[i], tray: __kl.trayCounts[0] }), free);
    check(apres.g?.t === 'mir' && apres.g.o === etat0.o && apres.tray === etat0.tray, `glisser interrompu par le système : la pièce revient sur sa case (pas dans la réserve)`);
    const d = await page.evaluate(() => JSON.parse(localStorage.getItem('kevlumen.sauvegarde')).parties['0']);
    check(d?.moves === 1, `glisser interrompu : aucun coup compté (${d?.moves} coup, 1 attendu)`);
    await ctx.close();
  }

  // --- bug : touche maintenue ---
  {
    const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    const page = await ctx.newPage();
    await page.goto(URL); await shown(page, 'title');
    await page.keyboard.press('Enter');
    await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    const i = await page.evaluate(() => __kl.kb.cell);
    await page.keyboard.press('1');
    await page.keyboard.down('Enter');
    await page.keyboard.down('Enter'); // répétition automatique (Entrée gardée enfoncée)
    await page.keyboard.up('Enter');
    check(await page.evaluate(i => __kl.grid[i]?.t === 'mir' && __kl.grid[i]?.o === 0, i), 'Entrée maintenue : la pièce est posée une fois, sans tourner ensuite');
    await page.keyboard.down('ArrowLeft'); await page.keyboard.down('ArrowLeft'); await page.keyboard.up('ArrowLeft');
    check((await kb(page)).cell === i - 2, 'une flèche maintenue continue de déplacer le curseur');
    await ctx.close();
  }
} finally {
  await browser.close();
  server.stop();
}

if (fails.length) { console.log(`\n${fails.length} échec(s).`); process.exit(1); }
console.log('\nManette et gestes interrompus : tout est bon.');
