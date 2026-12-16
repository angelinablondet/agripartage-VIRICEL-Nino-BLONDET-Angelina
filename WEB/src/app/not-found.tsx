import Link from 'next/link'

export default function Introuvable() {
  return (
    <>
      <h1 className="text-xl font-bold">Page introuvable</h1>
      <Link href="/" className="underline">
        Retour à l’accueil
      </Link>
    </>
  )
}
