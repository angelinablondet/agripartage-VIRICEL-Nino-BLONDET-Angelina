const EUROS = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' })
const NOMBRE = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 2 })

/** 186.4 → « 186,40 € » */
export function euros(montant: number): string {
  return EUROS.format(montant)
}

/** 3.5 → « 3,5 » */
export function decimal(valeur: number): string {
  return NOMBRE.format(valeur)
}

/** « 2026-08-16 » (format de l'API) → « 16/08/2026 » */
export function dateFr(iso: string): string {
  const [annee, mois, jour] = iso.split('-')
  return `${jour}/${mois}/${annee}`
}
