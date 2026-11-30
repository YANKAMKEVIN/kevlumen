import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { buildFixtures, serialize } from '../../natif/outils/fixtures';
import { LEVEL_DATA_FILE, levelDataKotlin } from '../../natif/outils/niveaux-kotlin';

/**
 * La version native (Kotlin) se teste contre natif/spec/*.json et embarque les niveaux en Kotlin.
 * Si les règles, les niveaux, le solveur ou la sauvegarde du jeu web changent, ce test échoue tant que
 * les fichiers n'ont pas été régénérés (npm run natif:fixtures, npm run natif:niveaux) : la CI native suit alors.
 */
describe('fixtures de conformité de la version native', () => {
  const built = buildFixtures();
  for (const [name, data] of Object.entries(built)) {
    it(`natif/spec/${name}.json est à jour`, () => {
      const onDisk = readFileSync(new URL(`../../natif/spec/${name}.json`, import.meta.url), 'utf8');
      expect(onDisk === serialize(data)).toBe(true);
    });
  }
  it('LevelData.kt reprend les niveaux du jeu web', () => {
    expect(readFileSync(LEVEL_DATA_FILE, 'utf8') === levelDataKotlin()).toBe(true);
  });
  it('couvre les 30 niveaux et leurs solutions', () => {
    const p = built.partie as { solutions: unknown[] };
    expect(p.solutions.length).toBe(30);
  });
});
