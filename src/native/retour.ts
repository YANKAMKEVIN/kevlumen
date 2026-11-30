/** Bouton retour d'Android : ce qu'il fait selon l'écran (logique pure, testée). */

/** 'quitter', ou le bouton du jeu que le retour presse (le même que Échap ou le bouton de retour). */
export type ActionRetour = 'quitter' | 'bHelpOk' | 'bSelBack' | 'bWinMenu' | 'bMenu';

export interface EtatRetour {
  /** Écran ouvert par-dessus le plateau, ou null (plateau seul). */
  ecran: 'title' | 'select' | 'win' | 'help' | null;
  /** Une partie est en cours (le plateau est derrière). */
  enJeu: boolean;
}

/**
 * Comme Échap : l'aide se referme, la liste des niveaux revient au titre, la victoire ouvre les
 * niveaux. Sur le plateau, le retour ouvre les niveaux (comme le bouton en haut à gauche) ;
 * au titre, il quitte l'appli.
 */
export function actionRetour(e: EtatRetour): ActionRetour {
  if (e.ecran === 'help') return 'bHelpOk';
  if (e.ecran === 'select') return 'bSelBack';
  if (e.ecran === 'win') return 'bWinMenu';
  if (e.ecran === null && e.enJeu) return 'bMenu';
  return 'quitter';
}
