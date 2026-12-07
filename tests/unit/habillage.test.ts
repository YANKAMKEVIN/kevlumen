// Habillage « banc d'optique » : verbe, lettrage embarqué, palette et contrastes, composants proscrits,
// animations légères, calques décoratifs qui ne prennent pas les touchers.
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import { BANC, contraste, luminance, melange } from '../../src/view/theme';

const ROOT = new URL('../../', import.meta.url).pathname;
const read = (p: string): string => readFileSync(join(ROOT, p), 'utf8');
const html = read('index.html');
const FEUILLES = ['src/style.css', ...readdirSync(join(ROOT, 'src/habillage')).map(f => `src/habillage/${f}`)];
const sansCommentaires = (c: string): string => c.replace(/\/\*[\s\S]*?\*\//g, '');
const css = FEUILLES.map(f => sansCommentaires(read(f))).join('\n');
const libelle = (id: string): string => {
  const m = html.match(new RegExp(`id="${id}"[^>]*>([\\s\\S]*?)</button>`));
  return (m?.[1] ?? '').replace(/<[^>]+>/g, '').trim();
};

describe('vocabulaire du banc', () => {
  it('le bouton principal dit « Allumer » ; plus aucun bouton « Jouer »', () => {
    expect(libelle('bPlay')).toBe('Allumer');
    for (const id of ['bPlay', 'bLevels', 'bHelp', 'bNext', 'bWinMenu', 'bHelpOk']) expect(libelle(id), id).not.toMatch(/^Jouer$/i);
    expect(libelle('bHelp')).toBe('Notice');
  });

  it('chaque bouton en rayon garde son libellé lisible et ses rayons décoratifs', () => {
    const boutons = html.match(/<button class="btn[^"]*"[\s\S]*?<\/button>/g) ?? [];
    expect(boutons).toHaveLength(6);
    for (const b of boutons) expect(b).toMatch(/<i class="in"><\/i><span class="lame">[^<]+<\/span><i class="out">/);
  });

  it('les étoiles sont devenues des raies (libellés), la sauvegarde ne change pas', () => {
    const ui = read('src/app/ui.ts');
    expect(ui).not.toContain('★');
    expect(ui).toContain("compte(stars, 'raie')");
    expect(read('src/engine/save.ts')).toContain('SAVE_VERSION = 3');
  });
});

describe('lettrage', () => {
  it('Syncopate est embarquée (woff2 latin, deux graisses) avec sa licence Apache 2.0', () => {
    for (const g of ['400', '700']) {
      const f = join(ROOT, `src/assets/fonts/syncopate-latin-${g}.woff2`);
      expect(existsSync(f), f).toBe(true);
      expect(readFileSync(f).subarray(0, 4).toString('latin1')).toBe('wOF2');
      expect(statSync(f).size).toBeLessThan(60_000);
      expect(css).toContain(`syncopate-latin-${g}.woff2`);
    }
    expect(read('src/assets/fonts/LICENSE-Syncopate.txt')).toMatch(/Apache License\s+Version 2\.0/);
  });

  it("aucune police ni ressource chargée depuis l'extérieur ; l'ancien lettrage a disparu", () => {
    expect(css).not.toMatch(/https?:\/\//);
    expect(css + read('src/main.ts') + read('package.json')).not.toMatch(/cormorant/i);
  });

  it('aucun texte sous 12 px', () => {
    const tailles = [...css.matchAll(/font(?:-size)?:[^;}]*?(\d+(?:\.\d+)?)px/g)].map(m => Number(m[1]));
    expect(tailles.length).toBeGreaterThan(10);
    expect(Math.min(...tailles)).toBeGreaterThanOrEqual(12);
  });
});

describe('palette et contrastes', () => {
  it('les teintes du canvas et du CSS sont les mêmes (planche : noir mat, blanc, rouge, jaune, bleu)', () => {
    expect(BANC).toEqual({ noir: '#0B0B0D', blanc: '#FFFFFF', rouge: '#FF4D6D', jaune: '#FFD23F', bleu: '#3DA5FF' });
    for (const [nom, hex] of Object.entries(BANC)) expect(css).toContain(`--${nom}:${hex}`);
  });

  it('contrastes AA (4,5) sur le noir mat : texte, texte atténué, teintes du spectre', () => {
    expect(luminance('#000000')).toBe(0);
    expect(contraste('#FFFFFF', '#000000')).toBeCloseTo(21, 5);
    expect(melange('#FFFFFF', '#000000', .5)).toBe('#808080');
    const dim = css.match(/--dim:rgba\(255,255,255,(\.\d+)\)/);
    expect(dim).not.toBeNull();
    expect(contraste(melange(BANC.blanc, BANC.noir, Number(dim?.[1])), BANC.noir)).toBeGreaterThanOrEqual(4.5);
    for (const t of [BANC.blanc, BANC.rouge, BANC.jaune, BANC.bleu]) expect(contraste(t, BANC.noir), t).toBeGreaterThanOrEqual(4.5);
    // la lame éclairée (bouton principal, niveau à faire) : texte noir sur blanc
    expect(contraste(BANC.noir, BANC.blanc)).toBeGreaterThanOrEqual(7);
  });
});

describe('composants proscrits et coût', () => {
  it('ni pastille arrondie, ni verre flouté, ni filtre, ni dégradé arc-en-ciel sur le titre', () => {
    expect(css).not.toMatch(/border-radius:\s*(999|\d{2,})px/);
    expect(css).not.toMatch(/backdrop-filter|[^-]filter:|background-clip:\s*text/);
    const rayons = [...css.matchAll(/border-radius:([^;}]+)/g)].flatMap(m => m[1].match(/\d+(?=px)/g) ?? []).map(Number);
    expect(Math.max(...rayons)).toBeLessThanOrEqual(3);
  });

  it('les animations ne touchent que transform et opacity', () => {
    const blocs = [...css.matchAll(/@keyframes\s+[\w-]+\s*\{((?:[^{}]*\{[^{}]*\})*)\s*\}/g)];
    expect(blocs.length).toBeGreaterThanOrEqual(4);
    for (const b of blocs) {
      const props = [...b[1].matchAll(/([a-z-]+)\s*:/g)].map(m => m[1]);
      for (const p of props) expect(['transform', 'opacity'], b[0].slice(0, 30)).toContain(p);
    }
    expect(css).toMatch(/prefers-reduced-motion:reduce\)\{\s*\*,\*::before,\*::after\{animation:none!important/);
    expect(css).toMatch(/html\.calm \*[^{]*\{animation:none!important/);
  });

  it('les calques décoratifs ne prennent pas les touchers', () => {
    for (const sel of ['.regle', '.montage', '.btn .in,.btn .out', '.chip .curseur', '.haut', '#tip', '.lb .st']) {
      const regle = css.match(new RegExp(sel.replace(/[.#]/g, '\\$&') + '\\{[^}]*\\}'));
      expect(regle?.[0], sel).toContain('pointer-events:none');
    }
    expect(css).toMatch(/\.hud>\*\{pointer-events:auto\}/);
  });

  it('aucun élément de hasard ou de date dans les écrans (captures reproductibles)', () => {
    expect(existsSync(join(ROOT, 'src/view/title.ts'))).toBe(false);
    expect(html).not.toMatch(/Date\(|Math\.random/);
  });
});
