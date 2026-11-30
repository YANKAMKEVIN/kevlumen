import { writeFileSync } from 'node:fs';
import { LEVEL_DATA_FILE, levelDataKotlin } from './niveaux-kotlin';

writeFileSync(LEVEL_DATA_FILE, levelDataKotlin());
console.log('LevelData.kt écrit');
