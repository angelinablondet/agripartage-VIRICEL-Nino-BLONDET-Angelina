import 'server-only'
import { ApiErreur } from '@/lib/api'
import type { EtatFormulaire } from '@/lib/etat'

/**
 * Transforme une erreur « métier » de l'API (400, 404, 409) en message pour le formulaire.
 * Les autres erreurs (API arrêtée, 500…) sont relancées : la page error.tsx les affiche.
 */
export function etatErreur(erreur: unknown): EtatFormulaire {
  if (erreur instanceof ApiErreur && erreur.estMetier) {
    return { message: erreur.message }
  }
  throw erreur
}

/** Texte d'un champ, sans espaces autour ; chaîne vide si absent. */
export function texte(donnees: FormData, nom: string): string {
  const valeur = donnees.get(nom)
  return typeof valeur === 'string' ? valeur.trim() : ''
}

/** Texte facultatif : null si le champ est vide (l'API attend null, pas ""). */
export function texteOuNull(donnees: FormData, nom: string): string | null {
  return texte(donnees, nom) || null
}

/** Nombre saisi à la française (« 186,40 ») ; null si vide ou invalide. */
export function nombre(donnees: FormData, nom: string): number | null {
  const brut = texte(donnees, nom).replace(/\s/g, '').replace(',', '.')
  if (brut === '') {
    return null
  }
  const valeur = Number(brut)
  return Number.isFinite(valeur) ? valeur : null
}
