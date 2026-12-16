# AgriPartage — CUMA du Haut-Limousin 🚜🌾

Application de gestion de la **CUMA du Haut-Limousin** (coopérative d'utilisation de matériel
agricole) : adhérents, matériel, réservations, bons de travail, atelier et facturation.
Elle remplace le planning papier, les carnets de bons et le classeur Excel de la trésorière.

Projet BTS SIO SLAM — Limousin Numérique Services · binôme Nino VIRICEL & Angelina BLONDET.

## Organisation du dépôt

| Dossier / fichier | Contenu |
|---|---|
| [`API/`](API/) | API Spring Boot 4.2 (Maven, Java 21) + `docker-compose.yml` (PostgreSQL, pgAdmin, Swagger UI) |
| `API/src/main/java/fr/lns/agripartage/<fonctionnalité>/` | Code rangé **par fonctionnalité** (`exploitation`, `categorie`, `materiel`, `salarie`…) : entité, énumérations, repository, service, contrôleur et DTO dans le même dossier — voir [décision D2](docs/analyse/decisions.md) |
| `API/src/main/java/fr/lns/agripartage/commun/` | Ce qui sert à toutes les fonctionnalités : configuration (CORS, OpenAPI) et gestion des erreurs |
| `API/src/test/java/` | Tests unitaires et tests de persistance (H2), rangés dans les mêmes dossiers que le code testé |
| [`WEB/`](WEB/) | Site Next.js 16 (React, TypeScript) ; rangement expliqué dans la fiche W00 |
| [`docs/analyse/`](docs/analyse/) | Analyse des données : MCD, diagramme de classes (sources Mermaid + PDF) |
| [`docs/API/procedures/`](docs/API/procedures/) | Fiches procédures de l'API (F00 à F11) |
| [`docs/WEB/procedures/`](docs/WEB/procedures/) | Fiches procédures du site Next.js (W00 à W11) — voir [décision D4](docs/analyse/decisions.md) |
| [`docs/SECURITE-FORGE.md`](docs/SECURITE-FORGE.md) | Mesures de sécurité de la forge GitHub et preuves |
| [`SECURITY.md`](SECURITY.md) | Signalement d'une vulnérabilité |
| [`.github/`](.github/) | CI, Dependabot, CODEOWNERS, modèles d'issue et de pull request |

## Prérequis

- **JDK 21 ou plus récent** (Temurin recommandé ; le code est compilé pour Java 21) et **Maven 3.9+**
- Versions : Spring Boot 4.2, Spring Framework 7, Hibernate 7, springdoc-openapi 3 ;
  images Docker : build `maven:3.10.0-eclipse-temurin-27`, exécution `eclipse-temurin:25-jre-alpine`
- **Docker Desktop** (Docker Compose v2) pour lancer la base et l'API
- Git, avec l'adresse e-mail *noreply* GitHub configurée

## Compiler et tester

Depuis le dossier `API/` :

```powershell
mvn -B verify
```

Les tests utilisent une base **H2 en mémoire** : aucune base externe n'est nécessaire.
La même commande est lancée par l'intégration continue à chaque pull request vers `main`.

## Lancer l'environnement de développement

Depuis le dossier `API/` :

```powershell
Copy-Item .env.example .env   # puis renseigner les valeurs obligatoires dans .env
docker compose up -d --build
```

| Service | URL |
|---|---|
| API Spring Boot | <http://localhost:8080> (santé : `/actuator/health`) |
| Swagger UI | <http://localhost:8081> |
| pgAdmin | <http://localhost:5050> (serveur « AgriPartage » préconfiguré) |
| PostgreSQL | `localhost:5432` |

Aucun identifiant n'est écrit dans le code : la configuration passe par les variables
d'environnement listées dans [`API/.env.example`](API/.env.example). Le fichier `.env`
est exclu par `.gitignore` et ne doit jamais être commité.

Pour lancer l'API hors Docker (base PostgreSQL du compose déjà démarrée) :

```powershell
$env:SPRING_DATASOURCE_USERNAME = "agripartage"
$env:SPRING_DATASOURCE_PASSWORD = "<mot de passe du .env>"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
$env:JWT_SECRET = "<JWT_SECRET du .env>"
$env:ADMIN_MOT_DE_PASSE = "<ADMIN_MOT_DE_PASSE du .env>"
mvn spring-boot:run
```

### Se connecter

Toutes les routes demandent un jeton, sauf `/actuator/health`, `/v3/api-docs` et la connexion.

1. Au premier démarrage, l'API crée le compte `gestion` (`ADMIN_IDENTIFIANT`) avec le mot de passe
   `ADMIN_MOT_DE_PASSE` du `.env` (12 caractères minimum).
2. Dans Swagger UI, appeler `POST /api/auth/connexion`, copier le `jeton` reçu (valable 2 h), puis le
   coller dans le bouton **Authorize**.
3. Créer les autres comptes avec `POST /api/utilisateurs`.

| Rôle | Droits |
|---|---|
| `ADHERENT` | Demander et annuler ses réservations, saisir et corriger ses bons, lire les bons et les factures de son exploitation |
| `RESPONSABLE` | Comme `ADHERENT`, et confirmer les réservations des matériels dont il est responsable |
| `ATELIER` | Interventions, pièces, état du matériel, lecture de tous les bons |
| `GESTION` | Tout, sauf confirmer une réservation à la place du responsable |

Les autres lectures (planning, matériel, tarifs, adhérents, quotas) sont ouvertes à tout utilisateur
connecté. Voir la [décision D6](docs/analyse/decisions.md).

## Modèle de données

Le modèle est décrit en Merise (MCD) et en UML (diagramme de classes) :

- MCD : [`docs/analyse/agripartage_mcd.pdf`](docs/analyse/agripartage_mcd.pdf) — source [`agripartage_mcd.mmd`](docs/analyse/agripartage_mcd.mmd)
- Diagramme de classes : [`docs/analyse/agripartage_classes.pdf`](docs/analyse/agripartage_classes.pdf) — source [`agripartage_classes.mmd`](docs/analyse/agripartage_classes.mmd)

Domaines couverts : **adhérents** (exploitation, agriculteur, quota annuel), **matériel et tarifs**
(matériel abstrait spécialisé en automoteur / outil attelé, catégorie, tarif annuel),
**réservations et utilisation** (réservation, bon de travail), **atelier** (salarié, intervention,
pièce) et **facturation** (facture mensuelle par exploitation).

### Stratégie d'héritage JPA

*À compléter avec la partie 3 : stratégie `@Inheritance` retenue pour `Materiel`
(`Automoteur` / `OutilAttele`) et justification.*

## Développer le site

Prérequis : **Node.js 24**. L'API doit tourner pour afficher des données. Depuis le dossier `WEB/` :

```powershell
Copy-Item .env.example .env.local   # adresse de l'API
npm ci
npm run dev
```

Le site s'ouvre sur <http://localhost:3000>. Avant chaque pull request, comme la CI :

```powershell
npm run typecheck
npm run lint
npx vitest run
npm run build
```

## Méthode de travail

- Une issue par classe ou groupe de classes, suivie dans GitHub Projects.
- Une branche par issue : `feature/<n°>-<sujet>` (ex. `feature/12-classe-reservation`).
- Chaque pull request ferme son issue (`Closes #12`), est relue par l'autre membre du
  binôme et doit passer la CI avant fusion. Aucun push direct sur `main`.
