import 'server-only' // ce fichier ne doit jamais partir dans le navigateur

/** Erreur renvoyée par l'API Spring Boot (format ProblemDetail : status, title, detail). */
export class ApiErreur extends Error {
  constructor(
    public readonly status: number,
    message: string,
  ) {
    super(message)
    this.name = 'ApiErreur'
  }

  /** 400, 404, 409… : une erreur « métier » à montrer à l'utilisateur. */
  get estMetier(): boolean {
    return this.status >= 400 && this.status < 500
  }
}

async function lireErreur(reponse: Response): Promise<ApiErreur> {
  let message = `Erreur ${reponse.status}`
  try {
    const probleme = (await reponse.json()) as { detail?: string; title?: string }
    message = probleme.detail ?? probleme.title ?? message
  } catch {
    // corps vide ou non JSON : on garde le message par défaut
  }
  return new ApiErreur(reponse.status, message)
}

/** Adresse de l'API, lue côté serveur uniquement (fichier .env.local). */
function urlApi(chemin: string): string {
  const base = process.env.API_URL
  if (!base) {
    throw new Error('Variable API_URL absente : copie .env.example en .env.local')
  }
  return base + chemin
}

/** GET : renvoie le JSON de la réponse, ou lève une ApiErreur. */
export async function apiLire<T>(chemin: string): Promise<T> {
  const reponse = await fetch(urlApi(chemin), { headers: { Accept: 'application/json' } })
  if (!reponse.ok) {
    throw await lireErreur(reponse)
  }
  return (await reponse.json()) as T
}

/** POST, PUT ou PATCH avec un corps JSON. */
export async function apiEnvoyer<T>(
  methode: 'POST' | 'PUT' | 'PATCH',
  chemin: string,
  corps?: unknown,
): Promise<T> {
  const reponse = await fetch(urlApi(chemin), {
    method: methode,
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: corps === undefined ? undefined : JSON.stringify(corps),
  })
  if (!reponse.ok) {
    throw await lireErreur(reponse)
  }
  return reponse.status === 204 ? (undefined as T) : ((await reponse.json()) as T)
}
