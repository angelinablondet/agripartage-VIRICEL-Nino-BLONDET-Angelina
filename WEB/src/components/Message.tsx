import type { EtatFormulaire } from '@/lib/etat'

/** Affiche le message renvoyé par une Server Action (erreur en rouge, succès en vert). */
export function Message({ etat }: { etat: EtatFormulaire }) {
  if (!etat.message) {
    return null
  }
  return (
    <p
      role={etat.succes ? 'status' : 'alert'}
      className={etat.succes ? 'text-green-800' : 'rounded bg-red-50 p-2 text-red-800'}
    >
      {etat.message}
    </p>
  )
}
