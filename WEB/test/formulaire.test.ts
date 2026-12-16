import { describe, expect, it } from 'vitest'
import { ApiErreur } from '@/lib/api'
import { etatErreur, nombre, texte, texteOuNull } from '@/lib/formulaire'

function formulaire(champs: Record<string, string>): FormData {
  const donnees = new FormData()
  Object.entries(champs).forEach(([nom, valeur]) => donnees.append(nom, valeur))
  return donnees
}

describe('lecture des champs', () => {
  it('accepte la virgule décimale française', () => {
    expect(nombre(formulaire({ prix: '186,40' }), 'prix')).toBe(186.4)
  })

  it('renvoie null pour un nombre vide ou invalide', () => {
    expect(nombre(formulaire({ prix: '' }), 'prix')).toBeNull()
    expect(nombre(formulaire({ prix: 'abc' }), 'prix')).toBeNull()
  })

  it('enlève les espaces et transforme le vide en null', () => {
    expect(texte(formulaire({ nom: '  Mazaud ' }), 'nom')).toBe('Mazaud')
    expect(texteOuNull(formulaire({ email: '' }), 'email')).toBeNull()
  })
})

describe('erreurs de l’API', () => {
  it('transforme un 409 en message pour le formulaire', () => {
    expect(etatErreur(new ApiErreur(409, 'Stock insuffisant'))).toEqual({ message: 'Stock insuffisant' })
  })

  it('relance une erreur technique (500, API arrêtée)', () => {
    expect(() => etatErreur(new ApiErreur(500, 'Erreur 500'))).toThrow('Erreur 500')
    expect(() => etatErreur(new TypeError('fetch failed'))).toThrow('fetch failed')
  })
})
