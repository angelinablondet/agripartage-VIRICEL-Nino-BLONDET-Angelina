'use client' // une page d'erreur est toujours un composant client

/** Pas de error.message : en production, Next.js le masque pour ne rien révéler du serveur. */
export default function PageErreur({ retry }: { error: unknown; retry: () => void }) {
  return (
    <div role="alert" className="flex flex-col gap-3 rounded bg-red-50 p-4">
      <h1 className="text-xl font-bold text-red-800">Une erreur est survenue</h1>
      <p>Le service est indisponible pour le moment. Réessaie dans quelques instants.</p>
      <button onClick={() => retry()} className="self-start underline">
        Réessayer
      </button>
    </div>
  )
}
