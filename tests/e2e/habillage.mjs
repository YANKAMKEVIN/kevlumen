// Habillage « banc d'optique » dans un vrai navigateur (Chromium), sur téléphone en portrait (360 × 800,
// Galaxy A17), petit téléphone (320 × 568) et téléphone couché : verbe « Allumer », lettrage Syncopate
// chargé depuis les fichiers du jeu, cibles tactiles d'au moins 48 px, texte d'au moins 12 px, rien qui
// déborde, aucun calque décoratif sous le doigt à la place d'un bouton, matière noire mate, raies de
// victoire, animations coupées quand le système le demande.
// Lancer : npm run habillage   (après npm run build)
import { chromium } from 'playwright';
import { mkdirSync } from 'node:fs';
import { startServer } from './serveur.mjs';

const server = await startServer();
const URL = server.url;
const OUT = process.env.SMOKE_SHOTS || 'test-results';
mkdirSync(OUT, { recursive: true });
const fails = [];
const check = (ok, msg) => { console.log(`${ok ? 'OK   ' : 'ÉCHEC'} ${msg}`); if (!ok) fails.push(msg); };
const shown = (page, id) => page.waitForFunction(i => { const el = document.getElementById(i); return !el.classList.contains('hide') && getComputedStyle(el).opacity === '1'; }, id, { timeout: 8000 });
const sleep = ms => new Promise(r => setTimeout(r, ms));

/** Relevé de l'écran ouvert : boutons trop petits, boutons masqués par un calque, textes trop petits, débordement. */
const releve = (page, racine) => page.evaluate((racine) => {
  const root = document.querySelector(racine);
  const visible = (el) => { const cs = getComputedStyle(el), r = el.getBoundingClientRect(); return cs.display !== 'none' && cs.visibility !== 'hidden' && r.width > 0 && r.height > 0; };
  const petits = [], masques = [], minuscules = [];
  for (const b of root.querySelectorAll('button')) {
    if (!visible(b)) continue;
    b.scrollIntoView({ block: 'center' });
    const r = b.getBoundingClientRect();
    const nom = b.id || b.className;
    if (r.width < 48 || r.height < 48) petits.push(`${nom} ${Math.round(r.width)}×${Math.round(r.height)}`);
    if (b.disabled) continue;
    // cinq points du bouton : c'est bien lui (ou son contenu) qui reçoit le toucher
    for (const [fx, fy] of [[.5, .5], [.12, .5], [.88, .5], [.5, .2], [.5, .8]]) {
      const hit = document.elementFromPoint(r.left + r.width * fx, r.top + r.height * fy);
      if (!hit || !(hit === b || b.contains(hit))) { masques.push(`${nom} (${fx},${fy}) -> ${hit ? hit.tagName + '.' + hit.className : 'rien'}`); break; }
    }
  }
  const tw = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  for (let n = tw.nextNode(); n; n = tw.nextNode()) {
    const el = n.parentElement;
    if (!n.textContent.trim() || !visible(el)) continue;
    const px = parseFloat(getComputedStyle(el).fontSize);
    if (px < 12) minuscules.push(`« ${n.textContent.trim().slice(0, 20)} » ${px}px`);
  }
  root.scrollTop = 0;
  return { petits, masques, minuscules, deborde: document.documentElement.scrollWidth - innerWidth, large: root.scrollWidth - root.clientWidth };
}, racine);

async function controler(page, nom, racine) {
  const r = await releve(page, racine);
  check(r.petits.length === 0, `${nom} : toutes les cibles tactiles font au moins 48 px${r.petits.length ? ' ; trop petites : ' + r.petits.join(', ') : ''}`);
  check(r.masques.length === 0, `${nom} : aucun calque décoratif ne prend le toucher d'un bouton${r.masques.length ? ' ; ' + r.masques.join(', ') : ''}`);
  check(r.minuscules.length === 0, `${nom} : aucun texte sous 12 px${r.minuscules.length ? ' ; ' + r.minuscules.join(', ') : ''}`);
  check(r.deborde <= 1 && r.large <= 1, `${nom} : rien ne déborde à l'horizontale (${r.deborde}, ${r.large})`);
}

/** Résout le niveau affiché à la souris (glisser-déposer puis clics pour tourner). */
async function resoudre(page) {
  const sol = await page.evaluate(() => __kl.L.sol);
  for (const s of sol) {
    const a = await page.evaluate(k => __kl.lay.slots[__trayKeys().indexOf(k)], s.t === 'flt' ? 'flt' + s.c : s.t);
    const c = await page.evaluate(([x, y]) => { const l = __kl.lay; return { x: l.ox + (x + .5) * l.cs, y: l.oy + (y + .5) * l.cs }; }, [s.x, s.y]);
    await page.mouse.move(a.x, a.y); await page.mouse.down(); await page.mouse.move(c.x, c.y, { steps: 8 }); await page.mouse.up();
    for (let i = 0; i < 6 && s.o !== undefined; i++) {
      if (await page.evaluate(([x, y]) => __kl.grid[y * __kl.L.w + x]?.o, [s.x, s.y]) === s.o) break;
      await page.mouse.click(c.x, c.y); await sleep(250);
    }
  }
}

const browser = await chromium.launch();
try {
  // --- Galaxy A17 en portrait ---
  const ctx = await browser.newContext({ viewport: { width: 360, height: 800 }, deviceScaleFactor: 2, reducedMotion: 'reduce' });
  const page = await ctx.newPage();
  const errors = [], dehors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('request', r => { if (!r.url().startsWith(`http://127.0.0.1:${server.port}/`) && !r.url().startsWith('data:')) dehors.push(r.url()); });
  await page.goto(URL);
  await page.evaluate(() => document.fonts.ready);
  await page.waitForFunction(() => window.__klArt !== undefined, null, { timeout: 15000 });

  check((await page.locator('#bPlay').innerText()).trim().toUpperCase() === 'ALLUMER', 'le bouton principal dit « Allumer »');
  check(await page.evaluate(() => ![...document.querySelectorAll('button')].some(b => /^jouer$/i.test(b.textContent.trim()))), 'plus aucun bouton « Jouer »');
  const polices = await page.evaluate(() => ({
    chargees: ['400', '700'].every(w => [...document.fonts].some(f => f.family.replace(/"/g, '') === 'Syncopate' && f.weight === w && f.status === 'loaded')),
    titre: getComputedStyle(document.querySelector('#title h1')).fontFamily,
    bouton: getComputedStyle(document.querySelector('#bPlay')).fontFamily,
  }));
  check(polices.chargees && /^"?Syncopate/.test(polices.titre) && /^"?Syncopate/.test(polices.bouton), `titre et boutons en Syncopate, chargée depuis le jeu (${polices.titre})`);
  const matiere = await page.evaluate(() => ({
    fond: getComputedStyle(document.getElementById('title')).backgroundColor,
    lame: getComputedStyle(document.querySelector('#bPlay .lame')).clipPath,
    rayon: Math.max(...[...document.querySelectorAll('#title button, #title .diapo')].map(e => parseFloat(getComputedStyle(e).borderTopLeftRadius))),
    titre: (() => { const h = document.querySelector('#title h1').getBoundingClientRect(); return { gauche: h.left, milieu: h.left + h.width / 2 }; })(),
  }));
  check(matiere.fond === 'rgb(11, 11, 13)', `écran titre sur le noir mat de la planche (${matiere.fond})`);
  check(matiere.lame.startsWith('polygon') && matiere.rayon <= 3, `boutons en lame de verre (parallélogramme), aucun coin arrondi (${matiere.rayon} px)`);
  check(matiere.titre.gauche < 40, `titre gravé à gauche, pas centré sur une affiche (bord gauche à ${Math.round(matiere.titre.gauche)} px)`);
  const repos = await page.evaluate(() => getComputedStyle(document.querySelector('#bPlay .in'), '::after').animationName);
  check(repos === 'none', `animations réduites demandées par le système : l'éclat du rayon ne bouge plus (${repos})`);
  await controler(page, 'titre 360 × 800', '#title');
  const tient = await page.evaluate(() => { const t = document.getElementById('title'); return t.scrollHeight <= t.clientHeight + 1; });
  check(tient, 'titre 360 × 800 : tout tient sans défiler');
  await page.screenshot({ path: `${OUT}/habillage-1-titre.png` });

  await page.click('#bHelp'); await shown(page, 'help');
  await controler(page, 'notice', '#help');
  await page.click('#bHelpOk'); await shown(page, 'title');
  await page.click('#bLevels'); await shown(page, 'select');
  await controler(page, 'niveaux', '#select');
  check(await page.locator('#chaps .lb .st i').count() === 9, 'chaque niveau ouvert montre ses trois raies (3 niveaux ouverts au départ)');
  await page.screenshot({ path: `${OUT}/habillage-2-niveaux.png` });
  await page.click('#bSelBack'); await shown(page, 'title');

  await page.click('#bPlay');
  await page.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
  await sleep(600);
  await controler(page, 'barre du haut en jeu', '.haut');
  const jeu = await page.evaluate(() => {
    const hud = document.getElementById('hud').getBoundingClientRect(), tip = document.getElementById('tip').getBoundingClientRect(), l = __kl.lay;
    return { hud: hud.bottom, tip: tip.bottom, plateau: l.oy, cs: l.cs, nom: getComputedStyle(document.getElementById('lvName')).fontFamily,
      pile: l.slots[0].s, bas: l.tray.y + l.tray.h, vh: innerHeight };
  });
  check(jeu.plateau >= jeu.tip && jeu.tip > jeu.hud, `la consigne est sous la barre, le plateau sous la consigne (${Math.round(jeu.hud)} < ${Math.round(jeu.tip)} <= ${jeu.plateau})`);
  check(jeu.cs >= 48 && jeu.pile >= 52 && jeu.bas <= jeu.vh, `cases de ${jeu.cs} px et piles de ${jeu.pile} px : le plateau reste jouable au doigt`);
  check(/^"?Syncopate/.test(jeu.nom), 'nom du niveau gravé en Syncopate');
  await page.screenshot({ path: `${OUT}/habillage-3-jeu.png` });

  await resoudre(page);
  await shown(page, 'win');
  await controler(page, 'victoire', '#win');
  const raies = await page.evaluate(() => ({ on: document.querySelectorAll('#winS i.on').length, nom: document.getElementById('winS').getAttribute('aria-label') }));
  check(raies.on === 3 && raies.nom === '3 raies sur 3', `victoire sans indice : trois raies allumées, annoncées (« ${raies.nom} »)`);
  await page.screenshot({ path: `${OUT}/habillage-4-victoire.png` });
  check(dehors.length === 0, `aucune requête hors du jeu${dehors.length ? ' : ' + dehors.slice(0, 3).join(', ') : ''}`);
  check(errors.length === 0, `aucune erreur console${errors.length ? ' : ' + errors.slice(0, 3).join(' | ') : ''}`);
  await ctx.close();

  // --- mouvement signature : l'éclat parcourt le rayon quand rien ne demande de le couper ---
  const mv = await browser.newContext({ viewport: { width: 360, height: 800 } });
  const mp = await mv.newPage();
  await mp.goto(URL);
  const anim = await mp.evaluate(() => {
    const a = getComputedStyle(document.querySelector('#bPlay .in'), '::after');
    return { nom: a.animationName, duree: a.animationDuration, effets: document.getAnimations().map(x => x.effect.getKeyframes().flatMap(k => Object.keys(k))).flat() };
  });
  const autres = [...new Set(anim.effets)].filter(k => !['offset', 'easing', 'composite', 'computedOffset', 'transform', 'opacity'].includes(k));
  check(anim.nom === 'eclat' && autres.length === 0, `au repos, un éclat parcourt le rayon (${anim.nom}, ${anim.duree}) ; animations sur transform et opacity seulement${autres.length ? ' ; aussi : ' + autres.join(', ') : ''}`);
  await mv.close();

  // --- petit téléphone et téléphone couché ---
  for (const [nom, vp] of [['petit téléphone 320 × 568', { width: 320, height: 568 }], ['téléphone couché 800 × 360', { width: 800, height: 360 }]]) {
    const c = await browser.newContext({ viewport: vp, deviceScaleFactor: 2, reducedMotion: 'reduce' });
    const p = await c.newPage();
    await p.goto(URL);
    await p.evaluate(() => document.fonts.ready);
    await controler(p, `titre ${nom}`, '#title');
    const dedans = await p.evaluate(() => ['bPlay', 'bLevels', 'bHelp', 'bFx'].every(id => { const b = document.getElementById(id).getBoundingClientRect(); return b.top >= 0 && b.bottom <= innerHeight && b.left >= 0 && b.right <= innerWidth; }));
    check(dedans, `titre ${nom} : les trois boutons et l'interrupteur sont à l'écran sans défiler`);
    await p.click('#bPlay');
    await p.waitForFunction(() => __kl.L && __kl.lay.slots.length > 0);
    await sleep(400);
    await controler(p, `barre du haut ${nom}`, '.haut');
    await p.screenshot({ path: `${OUT}/habillage-5-${vp.width}.png` });
    await c.close();
  }
} finally { await browser.close(); server.stop(); }
console.log(fails.length ? `\n${fails.length} échec(s).` : '\nHabillage : tout est bon.');
process.exit(fails.length ? 1 : 0);
