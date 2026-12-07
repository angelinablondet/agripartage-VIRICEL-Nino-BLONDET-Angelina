# Sécurisation de la forge GitHub — AgriPartage

Dépôt : <https://github.com/angelinablondet/agripartage-VIRICEL-Nino-BLONDET-Angelina> (public)
Binôme : Angelina BLONDET (`@angelinablondet`) · Nino VIRICEL (`@Nykolyro`)

Ce document reprend chaque mesure de la partie 2 du sujet : **où** elle est configurée,
**contre quoi** elle protège, et la **preuve** (capture dans [`docs/captures/`](captures/)).

> Légende : ✅ fait · ⏳ à faire / capture à ajouter

---

## 2.1 — Comptes et accès

| Mesure | Où | Protège contre | Preuve | État |
|---|---|---|---|---|
| 2FA activée sur les deux comptes | *Settings → Password and authentication → Two-factor authentication* (chaque compte) | Prise de contrôle d'un compte par vol ou réutilisation de mot de passe (hameçonnage, fuite) | `captures/2fa-angelina.png`, `captures/2fa-nino.png` | ⏳ |
| Coéquipier collaborateur, enseignant en lecture | *Settings → Collaborators* | Droits excessifs : modification ou suppression du dépôt par un compte qui n'en a pas besoin | `captures/collaborateurs.png` | ⏳ |
| Commits avec l'adresse noreply GitHub | *Settings → Emails → Keep my email addresses private* + *Block command line pushes that expose my email* ; en local : `git config user.email "<id>+<login>@users.noreply.github.com"` | Collecte de l'adresse personnelle dans l'historique public (spam, hameçonnage ciblé) | `captures/email-prive.png` + `git log --format='%an <%ae>'` | ⏳ |

**Justification du rôle de l'enseignant — principe du moindre privilège.**
On attribue à chacun le minimum de droits nécessaire à sa mission. L'enseignant doit
*relire le code et commenter les pull requests* : le rôle **Read** (lecture) suffit,
car il permet de cloner le dépôt, de commenter et de soumettre une revue.
Les rôles *Triage*, *Write*, *Maintain* ou *Admin* lui donneraient des droits inutiles
(pousser du code, gérer les issues, modifier les réglages). En cas de compromission de
son compte, l'impact sur le dépôt reste nul.

Le coéquipier reçoit le rôle **Write** : il doit pouvoir pousser ses branches et ouvrir
des pull requests, mais la protection de `main` l'empêche de pousser directement.

---

## 2.2 — Protection de la branche `main`

Configurée dans *Settings → Rules → Rulesets → « Protection main »* (cible : branche par défaut, statut **Active**).

| Règle | Protège contre | État |
|---|---|---|
| *Restrict updates* + *Require a pull request before merging* : aucun push direct | Code non relu poussé directement en production | ⏳ |
| *Required approvals* : **1**, *Dismiss stale pull request approvals when new commits are pushed* | Fusion sans relecture ; ajout de code après approbation | ⏳ |
| *Require review from Code Owners* | Modification de la couche modèle ou de `.github/` sans l'accord du binôme | ⏳ |
| *Require status checks to pass* : **`build`** (workflow CI) | Fusion de code qui ne compile pas ou casse les tests | ⏳ |
| *Block force pushes* + *Restrict deletions* | Réécriture ou effacement de l'historique de `main` | ⏳ |
| *Require signed commits* (bonus) | Usurpation d'identité de l'auteur d'un commit | ⏳ |

La personne qui ouvre une PR ne peut pas l'approuver elle-même : l'approbation vient
donc forcément de l'autre membre du binôme.

Fichier [`.github/CODEOWNERS`](../.github/CODEOWNERS) : le binôme est propriétaire de
`/API/src/main/java/**/model/` (et de `/.github/`).

**Preuve que la protection fonctionne** — push direct refusé :

```powershell
git switch main
git commit --allow-empty -m "test: push direct interdit"
git push origin main
# remote: error: GH013: Repository rule violations found for refs/heads/main.
# remote: - Changes must be made through a pull request.
git reset --hard origin/main   # on annule le commit de test en local
```

Captures : `captures/ruleset-main.png`, `captures/push-direct-refuse.png`

---

## 2.3 — Sécurité des dépendances et des secrets

| Mesure | Où | Protège contre | Preuve | État |
|---|---|---|---|---|
| Alertes Dependabot + mises à jour de sécurité | *Settings → Advanced Security → Dependabot alerts / security updates* | Utilisation d'une bibliothèque avec une vulnérabilité connue (CVE) | `captures/dependabot.png` | ⏳ |
| `.github/dependabot.yml` : Maven (`/API`), GitHub Actions et Docker, chaque semaine | [`.github/dependabot.yml`](../.github/dependabot.yml) | Dépendances obsolètes qui accumulent les failles | onglet *Insights → Dependency graph → Dependabot* | ✅ (fichier) |
| Secret scanning + push protection | *Settings → Advanced Security → Secret Protection / Push protection* | Fuite d'un jeton ou d'un mot de passe dans l'historique public | `captures/secret-scanning.png`, `captures/push-protection-bloque.png` | ⏳ |
| CodeQL (configuration par défaut, Java) | *Settings → Advanced Security → Code scanning → CodeQL analysis → Default* | Failles dans notre propre code (injection, désérialisation…) | `captures/codeql.png` | ⏳ |
| Signalement privé des vulnérabilités + `SECURITY.md` | *Settings → Advanced Security → Private vulnerability reporting* ; [`SECURITY.md`](../SECURITY.md) | Divulgation publique d'une faille avant correction | `captures/signalement-prive.png` | ⏳ |

**Preuve que la protection au push fonctionne** — faux secret bloqué.
Ne jamais utiliser un secret en service. Procédure :

1. Créer un jeton GitHub *fine-grained* **sans aucune permission**, avec une expiration de 1 jour
   (*Settings → Developer settings → Personal access tokens*).
2. Sur une branche jetable, en local uniquement :
   ```powershell
   git switch -c test/push-protection
   Set-Content test-secret.txt "token=<coller le jeton ici>"
   git add test-secret.txt
   git commit -m "test: push protection"
   git push origin test/push-protection
   # remote: error: GH013: Repository rule violations found ...
   # remote: - Push cannot contain secrets
   ```
3. Faire la capture, puis **révoquer le jeton** et supprimer la branche locale :
   `git switch main; git branch -D test/push-protection`.

Le push étant refusé, le secret n'entre jamais dans l'historique du dépôt.

---

## 2.4 — Hygiène du dépôt

| Mesure | Où | Protège contre | État |
|---|---|---|---|
| `.gitignore` Maven + IDE + secrets (`target/`, `.idea/`, `.vscode/`, `.env`, `.env.*`, `application-local.properties`, clés) | [`.gitignore`](../.gitignore) | Commit accidentel de binaires, de réglages personnels ou de secrets | ✅ |
| Aucun identifiant dans le code : configuration par variables d'environnement, documentées sans valeur réelle | [`API/.env.example`](../API/.env.example), [`API/docker-compose.yml`](../API/docker-compose.yml), [`application.properties`](../API/src/main/resources/application.properties) | Fuite de mots de passe dans un dépôt public | ✅ |
| README : présentation, prérequis, compilation/tests, modèle de données | [`README.md`](../README.md) | Projet inutilisable ou mal compris par un nouvel arrivant | ✅ |

Le `docker-compose.yml` refuse de démarrer si `POSTGRES_PASSWORD`, `PGADMIN_EMAIL` ou
`PGADMIN_PASSWORD` ne sont pas définis (syntaxe `${VAR:?message}`) : il n'existe aucun
mot de passe par défaut.

---

## 2.5 — Intégration continue et méthode de travail

| Mesure | Où | Protège contre | État |
|---|---|---|---|
| Workflow `mvn -B verify` à chaque PR vers `main` | [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) (job `build`) | Régression fusionnée sans être détectée | ✅ (fichier) |
| Jeton des workflows en lecture seule | `permissions: contents: read` dans le workflow + *Settings → Actions → General → Workflow permissions → Read repository contents* | Action compromise qui modifierait le dépôt avec le `GITHUB_TOKEN` | ✅ (fichier) / ⏳ (réglage) |
| Une issue par classe ou groupe de classes, suivie dans GitHub Projects | onglet *Issues* + *Projects* ; modèle [`.github/ISSUE_TEMPLATE/tache.yml`](../.github/ISSUE_TEMPLATE/tache.yml) | Travail non tracé, doublons entre membres du binôme | ⏳ |
| Une branche par issue (`feature/12-classe-reservation`), PR qui ferme l'issue (`Closes #12`) | modèle [`.github/pull_request_template.md`](../.github/pull_request_template.md) | Historique illisible, issues jamais fermées | ⏳ |

Captures : `captures/ci-verte.png`, `captures/workflow-permissions.png`, `captures/projects.png`

---

## Bonus — Commits signés

Signature par clé SSH (une fois par poste) :

```powershell
git config --global gpg.format ssh
git config --global user.signingkey "$env:USERPROFILE\.ssh\id_ed25519.pub"
git config --global commit.gpgsign true
```

Puis ajouter la clé publique comme **Signing key** dans *Settings → SSH and GPG keys*
et cocher *Require signed commits* dans le ruleset de `main`.
Les commits apparaissent alors avec le badge **Verified**.

Capture : `captures/commit-verified.png`
