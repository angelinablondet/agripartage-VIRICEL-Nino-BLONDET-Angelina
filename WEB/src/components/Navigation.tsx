import Link from 'next/link'

/** Une entrée par écran ; chacun ajoute la sienne quand il livre sa fiche. */
const LIENS: { href: string; libelle: string }[] = [{ href: '/exploitations', libelle: 'Exploitations' }]

export function Navigation() {
  return (
    <nav className="flex flex-wrap gap-4 bg-green-900 px-6 py-3 text-white">
      <Link href="/" className="font-bold">
        AgriPartage
      </Link>
      {LIENS.map((lien) => (
        <Link key={lien.href} href={lien.href} className="hover:underline">
          {lien.libelle}
        </Link>
      ))}
    </nav>
  )
}
