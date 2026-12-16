import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { ApiErreur, apiEnvoyer, apiLire } from '@/lib/api'

beforeEach(() => {
  vi.stubEnv('API_URL', 'http://api.test')
})

afterEach(() => {
  vi.unstubAllEnvs()
  vi.unstubAllGlobals()
})

it('lit le JSON renvoyé par l’API', async () => {
  const faux = vi.fn().mockResolvedValue(Response.json([{ id: 1, libelle: 'Moissonneuse' }]))
  vi.stubGlobal('fetch', faux) // on remplace fetch : pas besoin que l'API tourne

  const categories = await apiLire<{ libelle: string }[]>('/api/categories')

  expect(categories[0].libelle).toBe('Moissonneuse')
  expect(faux).toHaveBeenCalledWith('http://api.test/api/categories', expect.anything())
})

it('transforme un ProblemDetail en ApiErreur avec le detail', async () => {
  const probleme = { status: 409, title: 'Action impossible', detail: 'Stock insuffisant' }
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json(probleme, { status: 409 })))

  const appel = apiEnvoyer('POST', '/api/interventions/1/pieces', { pieceId: 1, quantite: 9 })

  await expect(appel).rejects.toEqual(new ApiErreur(409, 'Stock insuffisant'))
})
