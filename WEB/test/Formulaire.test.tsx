import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, it } from 'vitest'
import { Formulaire } from '@/components/Formulaire'

afterEach(cleanup) // vide la page simulée entre deux tests

it('affiche l’erreur et conserve la saisie', async () => {
  render(
    <Formulaire action={async () => ({ message: 'Cette valeur existe déjà' })} bouton="Créer">
      <input name="libelle" aria-label="Libellé" />
    </Formulaire>,
  )
  const champ = screen.getByLabelText<HTMLInputElement>('Libellé')
  fireEvent.change(champ, { target: { value: 'Moissonneuse' } })
  fireEvent.click(screen.getByRole('button', { name: 'Créer' }))

  expect((await screen.findByRole('alert')).textContent).toBe('Cette valeur existe déjà')
  expect(champ.value).toBe('Moissonneuse')
})

it('vide le formulaire après un succès', async () => {
  render(
    <Formulaire action={async () => ({ succes: true, message: 'Créée.' })} bouton="Créer">
      <input name="libelle" aria-label="Libellé" />
    </Formulaire>,
  )
  const champ = screen.getByLabelText<HTMLInputElement>('Libellé')
  fireEvent.change(champ, { target: { value: 'Semis' } })
  fireEvent.click(screen.getByRole('button', { name: 'Créer' }))

  await screen.findByRole('status')
  expect(champ.value).toBe('')
})
