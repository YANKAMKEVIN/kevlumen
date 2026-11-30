/**
 * Sauvegarde versionnée (niveaux réussis, étoiles, réglages), sans DOM.
 *
 * Règles :
 * - toute modification du format incrémente SAVE_VERSION et ajoute une étape à MIGRATIONS ;
 * - une sauvegarde abîmée ou plus récente que le jeu n'est jamais écrasée en silence :
 *   elle est mise de côté sous KEY + '.abimee' et le jeu repart des valeurs par défaut ;
 * - l'ancien format (clé 'kevlumen_v1', sans version) est repris une fois puis effacé ;
 * - un stockage absent ou bloqué (navigation privée) ne casse jamais le jeu.
 *
 * Historique : v1 { version, done, snd } ; v2 { version, done, settings: { sound } } ;
 * v3 { version, done, settings: { sound, reducedFx }, parties } (réglage « effets réduits » et
 * partie en cours de chaque niveau). Une partie en cours illisible est écartée seule : la
 * progression et les réglages sont gardés.
 */

export const KEY = 'kevlumen.sauvegarde';
export const BROKEN_KEY = KEY + '.abimee';
export const LEGACY_KEY = 'kevlumen_v1';
export const SAVE_VERSION = 3;
export const NB_NIVEAUX = 30;

/** Ce que la progression a besoin de connaître : numéro de niveau (0..29) -> meilleures étoiles (1..3). */
export interface Progress {
  done: Record<string, number>;
}

export interface Settings {
  /** Son et musique. */
  sound: boolean;
  /** Effets réduits (moins de particules et d'animations) ; null : suivre le réglage du système. */
  reducedFx: boolean | null;
}

/**
 * Partie en cours d'un niveau : pièces posées depuis la réserve [case, clé de réserve, orientation],
 * orientation des pièces fixes orientables [case, orientation], coups joués, indices utilisés.
 * L'historique d'annulation n'est pas gardé.
 */
export interface PartieSave {
  placed: [number, string, number][];
  rot: [number, number][];
  moves: number;
  hints: number;
}

export interface SaveData extends Progress {
  version: number;
  settings: Settings;
  /** Numéro de niveau (0..29) -> partie en cours (absente si le niveau est neuf ou fini). */
  parties: Record<string, PartieSave>;
}

/** Sous-ensemble de Storage utilisé (localStorage, ou un faux en test). */
export interface KVStore {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export function defaults(): SaveData {
  return { version: SAVE_VERSION, done: {}, settings: { sound: true, reducedFx: null }, parties: {} };
}

const intIn = (v: unknown, lo: number, hi: number): v is number =>
  Number.isInteger(v) && (v as number) >= lo && (v as number) <= hi;
const isObj = (v: unknown): v is Record<string, unknown> => !!v && typeof v === 'object' && !Array.isArray(v);
const validLevelKey = (k: string): boolean => /^\d+$/.test(k) && intIn(+k, 0, NB_NIVEAUX - 1);

type Raw = Record<string, unknown>;

/** Étapes de migration : MIGRATIONS[v] transforme une sauvegarde v en v+1. */
export const MIGRATIONS: Record<number, (d: Raw) => Raw> = {
  1: d => {
    const { snd, ...rest } = d;
    return { ...rest, version: 2, settings: { sound: typeof snd === 'boolean' ? snd : true } };
  },
  2: d => ({ ...d, version: 3, settings: { ...(isObj(d.settings) ? d.settings : {}), reducedFx: null }, parties: {} }),
};

/** Plus grande case possible (plateaux de 9 x 9 au plus ; marge large). */
const MAX_CELL_INDEX = 255;
const PIECE_KEY = /^(mir|spl|pri|flt[1-7])$/;
const isTuple = (v: unknown, n: number): v is unknown[] => Array.isArray(v) && v.length === n;

/** Forme d'une partie en cours (la cohérence avec le niveau est vérifiée par Puzzle.restore). */
export function isValidPartie(v: unknown): v is PartieSave {
  if (!isObj(v) || !Array.isArray(v.placed) || !Array.isArray(v.rot)) return false;
  if (!intIn(v.moves, 0, 1e6) || !intIn(v.hints, 0, 1e4)) return false;
  const placedOk = v.placed.every(p => isTuple(p, 3) && intIn(p[0], 0, MAX_CELL_INDEX)
    && typeof p[1] === 'string' && PIECE_KEY.test(p[1]) && intIn(p[2], 0, 3));
  return placedOk && v.rot.every(r => isTuple(r, 2) && intIn(r[0], 0, MAX_CELL_INDEX) && intIn(r[1], 0, 3));
}

/** Écarte les parties en cours illisibles (sans toucher au reste de la sauvegarde). */
function dropBadParties(d: Raw): Raw {
  const src = isObj(d.parties) ? d.parties : {};
  const parties: Record<string, PartieSave> = {};
  for (const [k, v] of Object.entries(src)) if (validLevelKey(k) && isValidPartie(v)) parties[k] = v;
  return { ...d, parties };
}

/** Amène une sauvegarde d'une version antérieure à SAVE_VERSION ; null si inconnue ou trop récente. */
export function migrate(d: unknown): Raw | null {
  if (!isObj(d)) return null;
  const v = d.version;
  if (!Number.isInteger(v) || (v as number) < 1 || (v as number) > SAVE_VERSION) return null;
  let out: Raw = structuredClone(d);
  while ((out.version as number) < SAVE_VERSION) {
    const step = MIGRATIONS[out.version as number];
    if (!step) return null;
    out = step(out);
  }
  return out;
}

export function isValid(d: unknown): d is SaveData {
  if (!isObj(d) || d.version !== SAVE_VERSION) return false;
  if (!isObj(d.settings) || typeof d.settings.sound !== 'boolean') return false;
  const fx = d.settings.reducedFx;
  if (fx !== null && typeof fx !== 'boolean') return false;
  if (!isObj(d.done) || !isObj(d.parties)) return false;
  for (const [k, v] of Object.entries(d.parties)) if (!validLevelKey(k) || !isValidPartie(v)) return false;
  for (const [k, v] of Object.entries(d.done)) {
    if (!validLevelKey(k) || !intIn(v, 1, 3)) return false;
  }
  return true;
}

/** Texte -> sauvegarde valide (migrée si besoin) et version d'origine, ou null. */
function parseWithVersion(text: string | null): { data: SaveData; from: number } | null {
  if (text == null) return null;
  let raw: unknown;
  try { raw = JSON.parse(text); } catch { return null; }
  const m = migrate(raw);
  const d = m && dropBadParties(m);
  return isValid(d) ? { data: d, from: (raw as Raw).version as number } : null;
}

/** Texte -> sauvegarde valide (migrée si besoin), ou null. */
export function parse(text: string | null): SaveData | null {
  return parseWithVersion(text)?.data ?? null;
}

/** Ancien format {done:{…}, snd} -> format actuel ; on garde ce qui est lisible. */
export function fromLegacy(text: string): SaveData | null {
  let raw: unknown;
  try { raw = JSON.parse(text); } catch { return null; }
  if (!isObj(raw)) return null;
  const d = defaults();
  if (typeof raw.snd === 'boolean') d.settings.sound = raw.snd;
  if (isObj(raw.done)) {
    for (const [k, v] of Object.entries(raw.done)) {
      if (validLevelKey(k) && intIn(v, 1, 3)) d.done[k] = v;
    }
  }
  return d;
}

/** Lit la sauvegarde ; reprend l'ancien format ; repart des valeurs par défaut si elle manque ou est abîmée. */
export function load(store: KVStore | null): SaveData {
  if (!store) return defaults();
  let text: string | null = null, legacy: string | null = null;
  try { text = store.getItem(KEY); legacy = store.getItem(LEGACY_KEY); } catch { return defaults(); }
  if (text == null) {
    if (legacy == null) return defaults();
    const d = fromLegacy(legacy) || defaults();
    if (write(store, d)) { try { store.removeItem(LEGACY_KEY); } catch { /* bloqué */ } }
    return d;
  }
  const p = parseWithVersion(text);
  if (p) {
    // une sauvegarde migrée est réécrite tout de suite au format actuel
    if (p.from !== SAVE_VERSION) write(store, p.data);
    return p.data;
  }
  try { store.setItem(BROKEN_KEY, text); store.removeItem(KEY); } catch { /* stockage plein ou bloqué */ }
  return defaults();
}

/** Écrit la sauvegarde ; refuse un état invalide ; false si le stockage est plein ou bloqué. */
export function write(store: KVStore | null, d: SaveData): boolean {
  if (!store || !isValid(d)) return false;
  try { store.setItem(KEY, JSON.stringify(d)); return true; } catch { return false; }
}
