'use client' // useActionState et les événements ne fonctionnent que dans le navigateur

import { startTransition, useActionState, useEffect, useRef } from 'react'
import { ETAT_INITIAL, type EtatFormulaire } from '@/lib/etat'
import { Message } from './Message'

type Action = (etat: EtatFormulaire, donnees: FormData) => Promise<EtatFormulaire>

/**
 * Formulaire relié à une Server Action : affiche le message renvoyé
 * (erreur de l'API ou succès) et désactive le bouton pendant l'envoi.
 * Les champs (children) sont écrits par le composant serveur qui l'utilise.
 */
export function Formulaire({
  action,
  bouton,
  children,
  className = 'flex flex-wrap items-end gap-3',
}: {
  action: Action
  bouton: string
  children?: React.ReactNode // aucun champ : un simple bouton d'action
  className?: string
}) {
  const [etat, envoyer, enCours] = useActionState(action, ETAT_INITIAL)
  const formulaire = useRef<HTMLFormElement>(null)

  // Avec <form action={…}>, React vide les champs après CHAQUE envoi, même refusé par l'API :
  // l'utilisateur perdrait sa saisie. On envoie donc nous-mêmes…
  function soumettre(evenement: React.FormEvent<HTMLFormElement>) {
    evenement.preventDefault()
    const donnees = new FormData(evenement.currentTarget)
    startTransition(() => envoyer(donnees))
  }

  // … et on ne vide le formulaire qu'en cas de succès.
  useEffect(() => {
    if (etat.succes) formulaire.current?.reset()
  }, [etat])

  return (
    <form ref={formulaire} onSubmit={soumettre} className={className}>
      {children}
      <button
        type="submit"
        disabled={enCours}
        className="rounded bg-green-800 px-4 py-2 text-white hover:bg-green-900 disabled:opacity-50"
      >
        {enCours ? 'Envoi…' : bouton}
      </button>
      <Message etat={etat} />
    </form>
  )
}
