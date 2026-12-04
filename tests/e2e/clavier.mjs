// Clavier, accessibilité, partie en cours et effets réduits, dans un vrai navigateur (Chromium).
// Le plateau se joue entièrement au clavier (6 niveaux variés résolus sans souris), les écrans
// prennent le focus et se ferment avec Échap, la partie en cours d'un niveau survit au rechargement,
// le réglage « Effets réduits » est gardé et suit le système par défaut.
// Lancer : npm run clavier   (après npm run build)
import { chromium, devices } from 'playwright';
import { mkdirSync } from 'node:fs';
import { startServer } from './serveur.mjs';

const server = await startServer();
const URL = server.url;
const OUT = process.env.SMOKE_SHOTS || 'test-results';
const KEY = 'kevlumen.sauvegarde';
mkdirSync(OUT, { recursive: true });
const sleep = ms => new Promise(r => setTimeout(r, ms));
const fails = [];
const check = (ok, msg) => { console.log(`${ok ? 'OK   ' : 'ÉCHEC'} ${msg}`); if (!ok) fails.push(msg); };

const focused = page => page.evaluate(() => document.activeElement?.id || document.activeElement?.className || '');
const kb = page => page.evaluate(() => ({ ...__kl.kb }));
const save = page => page.evaluate(k => JSON.parse(localStorage.getItem(k) || 'null'), KEY);
/** Attend la fin du fondu d'un écran (opacité 1) avant d'agir dessus. */
const shown = (page, id) => page.waitForFunction(i => { const el = document.getElementById(i); return !el.classList.contains('hide') && getComputedStyle(el).opacity === '1'; }, id, { timeout: 8000 });

/** Amène le curseur du clavier sur la case (x, y) avec les flèches. */
async function goTo(page, x, y) {
  if (!(await kb(page)).on) await page.keyboard.press('ArrowRight');
  const w = await page.evaluate(() => __kl.L.w);
  for (let n = 0; n < 40; n++) {
    const c = (await kb(page)).cell, cx = c % w, cy = (c / w) | 0;
    if (cx === x && cy === y) return;
    await page.keyboard.press(cx < x ? 'ArrowRight' : cx > x ? 'ArrowLeft' : cy < y ? 'ArrowDown' : 'ArrowUp');
  }
}
const orient = (page, x, y) => page.evaluate(([x, y]) => __kl.grid[y * __kl.L.w + x]?.o ?? null, [x, y]);

/** Résout le niveau affiché uniquement au clavier, d'après la solution enregistrée. */
async function solveByKeyboard(page) {
  const L = await page.evaluate(() => ({ sol: __kl.L.sol, solRot: __kl.L.solRot || [] }));
  for (const s of L.sol) {
    await goTo(page, s.x, s.y);
    const keys = await page.evaluate(() => __trayKeys());
    await page.keyboard.press(String(keys.indexOf(s.t === 'flt' ? 'flt' + s.c : s.t) + 1));
    await page.keyboard.press('Enter');
    for (let r = 0; r < 4 && s.t !== 'flt' && (await orient(page, s.x, s.y)) !== s.o; r++) await page.keyboard.press('Enter');
  }
  for (const s of L.solRot) {
    await goTo(page, s.x, s.y);
    for (let r = 0; r < 4 && (await orient(page, s.x, s.y)) !== s.o; r++) await page.keyboard.press('Enter');
  }
  await page.waitForFunction(() => __kl.won, null, { timeout: 8000 }).catch(() => {});
  return page.evaluate(() => __kl.won);
}

const browser = await chromium.launch();
try {
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  await page.goto(URL);

  // --- écrans au clavier ---
  check(await focused(page) === 'bPlay', 'écran titre : le focus est sur « Allumer »');
  await page.keyboard.press('Tab'); await page.keyboard.press('Tab');
  check(await focused(page) === 'bHelp', 'Tab parcourt les boutons de l\'écran titre');
  await page.keyboard.press('Enter'); await shown(page, 'help');
  check(await focused(page) === 'helpCard', 'aide ouverte : le focus est dans la fenêtre (lecture depuis le début)');
  check(await page.locator('#help').getAttribute('role') === 'dialog', 'l\'aide est annoncée comme une fenêtre');
  check((await page.locator('#help').innerText()).includes('Au clavier'), 'l\'aide explique le jeu au clavier');
  await page.keyboard.press('Escape'); await shown(page, 'title');
  check(await focused(page) === 'bPlay', 'Échap ferme l\'aide et rend le focus à l\'écran titre');
  await page.click('#bLevels'); await shown(page, 'select');
  check((await focused(page)).includes('lb'), 'écran des niveaux : le focus est sur un niveau');
  await page.keyboard.press('Escape'); await shown(page, 'title');
  check(await focused(page) === 'bPlay', 'Échap ferme l\'écran des niveaux');

  // --- jeu complet au clavier ---
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
  check(await focused(page) === 'c', 'Entrée sur « Allumer » : le plateau a le focus');
  check((await kb(page)).on, 'le curseur du clavier apparaît sur le plateau');
  check(/^Niveau 1, Première lueur\..*colonne/is.test(await page.locator('#sr').innerText()), 'le niveau puis la case visée sont annoncés aux lecteurs d\'écran');
  await page.keyboard.press('ArrowLeft');
  check(/colonne \d+, ligne \d+/i.test(await page.locator('#sr').innerText()), 'chaque case visée est décrite (zone lue par les lecteurs d\'écran)');
  const levels = [0, 1, 7, 11, 14, 29];
  const ratés = [];
  for (const n of levels) {
    await page.evaluate(n => __kl.startLevel(n), n);
    await page.waitForFunction(n => __kl.L === __kl.LEVELS[n], n);
    if (!await solveByKeyboard(page)) ratés.push(n + 1);
    if (n === 14) await page.screenshot({ path: `${OUT}/clavier-1-prisme.png` });
  }
  check(ratés.length === 0, `niveaux 1, 2, 8, 12, 15 et 30 résolus sans souris (miroirs, pièces fixes, séparateur, filtre, prisme)${ratés.length ? ' ; ratés : ' + ratés.join(', ') : ''}`);
  await shown(page, 'win');
  check(await focused(page) === 'bWinMenu', 'dernier niveau gagné : le focus va sur le bouton restant (« Niveaux »)');
  check(await page.locator('#hud').evaluate(el => el.hasAttribute('inert')), 'écran de victoire : la barre du haut ne prend plus le focus');
  check(await page.locator('#c').getAttribute('tabindex') === '-1', 'écran de victoire : le plateau ne prend plus le focus');
  check((await save(page))?.done?.[29] === 3, 'victoire au clavier enregistrée (3 étoiles)');

  // pièces au clavier : prendre, lâcher, poser, reprendre, aperçu des rayons
  await page.evaluate(() => __kl.startLevel(2));
  await page.waitForFunction(() => __kl.L === __kl.LEVELS[2]);
  await page.keyboard.press('ArrowDown');
  const free = await page.evaluate(() => __kl.grid.findIndex(g => !g));
  const w3 = await page.evaluate(() => __kl.L.w);
  await goTo(page, free % w3, (free / w3) | 0);
  await page.keyboard.press('1');
  check((await kb(page)).held === 0, 'touche 1 : la première pile de la réserve est en main');
  check((await page.locator('#sr').innerText()).includes('en main'), 'pièce en main annoncée');
  await page.keyboard.press('Escape');
  check((await kb(page)).held === -1 && (await kb(page)).on, 'Échap lâche la pièce (le curseur reste)');
  await page.keyboard.press('1'); await page.keyboard.press('Enter');
  check(await page.evaluate(i => __kl.grid[i]?.t, free) === 'mir', 'Entrée pose la pièce sur la case visée');
  await page.keyboard.press('Enter');
  check(await page.evaluate(i => __kl.grid[i]?.o, free) === 1, 'Entrée sur une pièce posée la fait tourner');
  await page.keyboard.press('Delete');
  check(await page.evaluate(i => __kl.grid[i], free) === null && (await page.evaluate(() => __kl.trayCounts[0])) === 2
    && await page.evaluate(() => document.querySelector('#sr').textContent.includes('rendu')), 'Suppr rend la pièce à la réserve');
  await page.keyboard.press('Control+z');
  check(await page.evaluate(i => __kl.grid[i]?.t, free) === 'mir', 'Ctrl+Z annule la reprise');
  await page.mouse.click(5, 790);
  check(!(await kb(page)).on, 'un clic de souris cache le curseur du clavier');
  await page.keyboard.press('h');
  check(await page.evaluate(() => document.querySelector('#sr').textContent.includes('Indice')), 'H montre un indice');
  await page.keyboard.press('r');
  check(await page.evaluate(() => __kl.grid.filter(g => g && !g.fixed).length) === 0, 'R recommence le niveau');

  // --- bug corrigé : annuler pendant un glisser ne duplique plus la pièce ---
  {
    const lay = await page.evaluate(() => __kl.lay);
    const cc = i => [lay.ox + ((i % w3) + .5) * lay.cs, lay.oy + (((i / w3) | 0) + .5) * lay.cs];
    const cells = await page.evaluate(() => __kl.grid.map((g, i) => (g ? -1 : i)).filter(i => i >= 0));
    const [ax, ay] = cc(cells[0]), [bx, by] = cc(cells[3]);
    const s = lay.slots[0];
    await page.mouse.move(s.x, s.y); await page.mouse.down(); await page.mouse.move(ax, ay, { steps: 8 }); await page.mouse.up();
    await page.mouse.move(ax, ay); await page.mouse.down(); await page.mouse.move(bx, by, { steps: 8 });
    await page.keyboard.press('Control+z');
    await page.mouse.up();
    const n = await page.evaluate(() => ({ board: __kl.grid.filter(g => g && !g.fixed).length, tray: __kl.trayCounts[0] }));
    check(n.board === 1 && n.tray === 1, `Ctrl+Z pendant un glisser : la pièce revient à sa place, sans double (${n.board} sur le plateau + ${n.tray} en réserve, 1 + 1 attendus)`);
    await page.keyboard.press('r');
  }

  // --- partie en cours gardée ---
  {
    const cells = await page.evaluate(() => __kl.grid.map((g, i) => (g ? -1 : i)).filter(i => i >= 0));
    await goTo(page, cells[0] % w3, (cells[0] / w3) | 0);
    await page.keyboard.press('1'); await page.keyboard.press('Enter'); await page.keyboard.press('Enter');
    await page.keyboard.press('h');
    const d = await save(page);
    check(JSON.stringify(d?.parties?.[2]) === JSON.stringify({ placed: [[cells[0], 'mir', 1]], rot: [], moves: 2, hints: 1 }), 'la partie en cours est écrite à chaque coup (pièce, orientation, coups, indice)');
    await page.reload();
    await page.click('#bLevels'); await shown(page, 'select');
    await page.locator('.lb').nth(2).click();
    await page.waitForFunction(() => __kl.L === __kl.LEVELS[2]);
    check(await page.evaluate(i => __kl.grid[i]?.t === 'mir' && __kl.grid[i]?.o === 1, cells[0]), 'après rechargement : la pièce posée est retrouvée, même orientation');
    check(await page.evaluate(() => __kl.trayCounts[0]) === 1 && await page.evaluate(() => document.querySelector('#tip').textContent.startsWith('Partie reprise')), 'après rechargement : réserve juste et message « Partie reprise »');
    // un indice déjà pris reste compté : la victoire donne 2 étoiles
    await goTo(page, cells[0] % w3, (cells[0] / w3) | 0); await page.keyboard.press('Delete');
    await solveByKeyboard(page);
    await shown(page, 'win');
    check(await page.locator('#winS i.on').count() === 2, 'l\'indice pris avant le rechargement compte encore (2 étoiles)');
    check((await save(page))?.parties?.[2] === undefined, 'niveau gagné : sa partie en cours est effacée');
    await page.keyboard.press('Escape'); await shown(page, 'select');
    check(true, 'Échap sur l\'écran de victoire ouvre les niveaux');

    // partie abîmée : le niveau repart de zéro, la progression est gardée
    await page.evaluate(k => { const d = JSON.parse(localStorage.getItem(k)); d.parties[4] = { placed: [[0, 'pri', 0]], rot: [], moves: 1, hints: 0 }; d.parties[5] = 'abîmée'; localStorage.setItem(k, JSON.stringify(d)); }, KEY);
    await page.reload();
    await page.evaluate(() => __kl.startLevel(4));
    check(await page.evaluate(() => __kl.grid.filter(g => g && !g.fixed).length) === 0, 'partie incohérente avec le niveau : le niveau repart de zéro');
    const d2 = await save(page);
    check(d2.done[29] === 3 && d2.parties[4] === undefined && d2.parties[5] === undefined, 'parties abîmées écartées, progression gardée');
  }

  // --- effets réduits ---
  {
    await page.evaluate(() => __kl.startLevel(0));
    await page.locator('#bMenu').click(); await shown(page, 'select');
    await page.click('#bSelBack'); await shown(page, 'title');
    const chip = page.locator('#bFx');
    check(await chip.getAttribute('aria-checked') === 'false' && !(await page.evaluate(() => __kl.fx)), 'effets complets par défaut (système sans préférence)');
    const burst = async () => {
      await page.evaluate(() => __kl.startLevel(0));
      await page.waitForFunction(() => __kl.particles === 0, null, { timeout: 8000 });
      await page.keyboard.press('ArrowDown');
      await solveByKeyboard(page);
      await sleep(300);
      return page.evaluate(() => __kl.particles);
    };
    const full = await burst();
    await page.evaluate(() => document.getElementById('bWinMenu').click());
    await shown(page, 'select'); await page.click('#bSelBack'); await shown(page, 'title');
    await chip.click();
    check(await chip.getAttribute('aria-checked') === 'true' && await page.evaluate(() => document.documentElement.classList.contains('calm')), 'interrupteur « Effets réduits » : activé');
    check((await save(page))?.settings?.reducedFx === true, 'effets réduits : réglage sauvegardé');
    const calm = await burst();
    check(calm * 2 < full, `effets réduits : bien moins d'éclats à la victoire (${calm} contre ${full})`);
    await page.reload();
    check(await page.evaluate(() => __kl.fx) && await page.locator('#bFx').getAttribute('aria-checked') === 'true', 'effets réduits : gardés après rechargement');
    await page.screenshot({ path: `${OUT}/clavier-2-titre-effets.png` });
  }
  check(errors.length === 0, `aucune erreur console${errors.length ? ' : ' + errors.slice(0, 3).join(' | ') : ''}`);
  await ctx.close();

  // système réglé sur « réduire les animations » : effets réduits d'office, sans rien toucher
  const rm = await browser.newContext({ viewport: { width: 800, height: 700 }, reducedMotion: 'reduce' });
  const rp = await rm.newPage();
  await rp.goto(URL);
  check(await rp.evaluate(() => __kl.fx) && await rp.locator('#bFx').getAttribute('aria-checked') === 'true', 'système « animations réduites » : effets réduits d\'office');
  await rm.close();

  // au doigt : l'interrupteur est une vraie cible (44 px) et reste à l'écran sur petit téléphone
  const ph = await browser.newContext({ ...devices['iPhone SE'] });
  const pp = await ph.newPage();
  await pp.goto(URL);
  const box = await pp.locator('#bFx').boundingBox();
  check(box && box.height >= 44 && box.y + box.height <= 568, `iPhone SE : interrupteur des effets à l'écran et assez grand (${box ? Math.round(box.height) : '?'} px)`);
  await pp.tap('#bFx');
  check(await pp.evaluate(() => __kl.fx), 'iPhone SE : interrupteur actionnable au doigt');
  await ph.close();

  // téléphone couché : écran titre et aide entiers (le titre était coupé en haut, impossible à faire défiler)
  const ls = await browser.newContext({ ...devices['Pixel 7'], viewport: { width: 915, height: 412 } });
  const lp = await ls.newPage();
  await lp.goto(URL);
  const top = await lp.evaluate(() => { document.getElementById('title').scrollTop = 0; return document.querySelector('#title h1').getBoundingClientRect().top; });
  check(top >= 0, `Pixel 7 couché : le titre « KevLumen » est entièrement visible (haut à ${Math.round(top)} px)`);
  await lp.tap('#bHelp'); await shown(lp, 'help');
  const helpTop = await lp.evaluate(() => { document.getElementById('help').scrollTop = 0; return document.getElementById('helpT').getBoundingClientRect().top; });
  check(helpTop >= 0, `Pixel 7 couché : le haut de l'aide est atteignable (${Math.round(helpTop)} px)`);
  await lp.screenshot({ path: `${OUT}/clavier-3-paysage-aide.png` });
  await ls.close();
} finally { await browser.close(); server.stop(); }
console.log(fails.length ? `\n${fails.length} échec(s).` : '\nClavier et accessibilité : tout est bon.');
process.exit(fails.length ? 1 : 0);
