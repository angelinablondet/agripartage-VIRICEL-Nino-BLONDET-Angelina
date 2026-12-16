/**
 * Ce qu'une Server Action renvoie au formulaire qui l'a appelée.
 * Fichier sans import serveur : utilisable dans un composant client.
 */
export type EtatFormulaire = {
  message?: string
  succes?: boolean
}

export const ETAT_INITIAL: EtatFormulaire = {}
