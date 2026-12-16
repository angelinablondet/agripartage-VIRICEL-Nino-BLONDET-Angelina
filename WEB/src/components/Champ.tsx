/** Un libellé et son champ, toujours présentés de la même façon. */
export function Champ({ libelle, children }: { libelle: string; children: React.ReactNode }) {
  return (
    <label className="flex flex-col gap-1 text-sm font-medium">
      {libelle}
      {children}
    </label>
  )
}
