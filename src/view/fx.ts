/**
 * Niveau d'effets visuels. « Effets réduits » (réglage du joueur, ou du système par défaut) :
 * quatre fois moins d'éclats, pas d'étincelles autour des cristaux ni de feu d'artifice de
 * victoire, pas de poussières ni de rayons décoratifs sur l'écran titre. Le jeu lui-même
 * (rayons, propagation, cristaux) ne change pas. Sans DOM.
 */
export const fx = { reduced: false };

/** Nombre d'éclats à faire jaillir selon le niveau d'effets (au moins 1). */
export function burstCount(n: number): number {
  return fx.reduced ? Math.max(1, Math.ceil(n / 4)) : n;
}
