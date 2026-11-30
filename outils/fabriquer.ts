/**
 * Fabrique un niveau et l'écrit dans outils/out/<n>.json (à recopier dans src/engine/levels.ts).
 * Usage : npm run niveaux -- <numéro de 0 à 29>
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { fabriquer } from './build';

const li = Number(process.argv[2]);
if (!Number.isInteger(li) || li < 0 || li > 29) {
  console.error('Usage : npm run niveaux -- <numéro de 0 à 29>');
  process.exit(1);
}
const dir = new URL('./out/', import.meta.url);
mkdirSync(dir, { recursive: true });
writeFileSync(new URL(`${li}.json`, dir), JSON.stringify(fabriquer(li)));
