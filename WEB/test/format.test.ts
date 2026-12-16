import { expect, it } from 'vitest'
import { dateFr, euros } from '@/lib/format'

it('affiche les montants en euros à la française', () => {
  // Intl sépare les milliers par une espace insécable fine : on la normalise pour comparer
  expect(euros(3725.4).replace(/\s/g, ' ')).toBe('3 725,40 €')
})

it('affiche les dates au format JJ/MM/AAAA', () => {
  expect(dateFr('2026-08-16')).toBe('16/08/2026')
})
