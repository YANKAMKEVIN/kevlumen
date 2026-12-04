/**
 * Banc d'optique : les teintes de l'habillage dessiné sur le canvas (table, réserve, curseur).
 * Les mêmes valeurs sont déclarées en CSS dans src/habillage/banc.css (un test vérifie qu'elles concordent).
 * Sans DOM.
 */
export const BANC = {
  noir: '#0B0B0D',
  blanc: '#FFFFFF',
  rouge: '#FF4D6D',
  jaune: '#FFD23F',
  bleu: '#3DA5FF',
} as const;

/** Table optique : plaque noire mate, lignes gravées, trous aux croisements. */
export const TABLE = {
  plaque: 'rgba(11,11,13,.86)',
  bord: 'rgba(255,255,255,.34)',
  ligne: 'rgba(255,255,255,.075)',
  trou: 'rgba(255,255,255,.3)',
  survol: 'rgba(255,255,255,.1)',
  /** Rayon des coins : une plaque usinée, pas une carte arrondie. */
  coin: 2,
} as const;

/** Luminance relative d'une couleur #RRGGBB (WCAG 2). */
export function luminance(hex: string): number {
  const n = parseInt(hex.slice(1), 16);
  const lin = (v: number): number => { const s = v / 255; return s <= .03928 ? s / 12.92 : ((s + .055) / 1.055) ** 2.4; };
  return .2126 * lin((n >> 16) & 255) + .7152 * lin((n >> 8) & 255) + .0722 * lin(n & 255);
}

/** Rapport de contraste entre deux couleurs #RRGGBB (de 1 à 21). */
export function contraste(a: string, b: string): number {
  const la = luminance(a), lb = luminance(b);
  return (Math.max(la, lb) + .05) / (Math.min(la, lb) + .05);
}

/** Couleur `hex` posée sur `fond` avec l'opacité `alpha` (pour mesurer le contraste d'un texte atténué). */
export function melange(hex: string, fond: string, alpha: number): string {
  const a = parseInt(hex.slice(1), 16), b = parseInt(fond.slice(1), 16);
  const ch = (sh: number): number => Math.round(((a >> sh) & 255) * alpha + ((b >> sh) & 255) * (1 - alpha));
  return '#' + [16, 8, 0].map(sh => ch(sh).toString(16).padStart(2, '0')).join('');
}
