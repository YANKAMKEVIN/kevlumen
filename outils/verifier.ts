/**
 * Refabrique les niveaux et vérifie qu'ils sont identiques à ceux du jeu (src/engine/levels.ts).
 * Usage : npm run niveaux:verifier [-- 0 5 12]   (tous les niveaux par défaut, quelques minutes)
 */
import { LEVELS } from '../src/engine/levels';
import { fabriquer } from './build';

const which = process.argv.slice(2).map(Number);
const list = which.length ? which : LEVELS.map((_, i) => i);
const diff: number[] = [];
for (const li of list) {
  const t0 = Date.now();
  const same = JSON.stringify(fabriquer(li, () => {})) === JSON.stringify(LEVELS[li]);
  console.log(`${same ? 'OK   ' : 'ÉCART'} niveau ${li + 1} « ${LEVELS[li].name} » (${Date.now() - t0} ms)`);
  if (!same) diff.push(li + 1);
}
console.log(diff.length ? `\nNiveaux différents : ${diff.join(', ')}` : `\n${list.length} niveau(x) refabriqué(s) à l'identique.`);
process.exit(diff.length ? 1 : 0);
