# Politique de sécurité

## Signaler une vulnérabilité

Merci de **ne pas** ouvrir d'issue publique pour une faille de sécurité.

Utilisez le signalement privé de GitHub :
onglet **Security** du dépôt, puis **Report a vulnerability**
(ou directement : <https://github.com/angelinablondet/agripartage-VIRICEL-Nino-BLONDET-Angelina/security/advisories/new>).

Merci d'indiquer :
- une description de la faille et son impact ;
- les étapes pour la reproduire ;
- la version ou la branche concernée.

Nous accusons réception sous 7 jours et vous tenons informé de la correction.

## Versions prises en charge

Seule la branche `main` est maintenue.

## Bonnes pratiques appliquées au dépôt

- Aucun identifiant dans le code : la configuration sensible passe par des variables
  d'environnement (modèle : `API/.env.example`, le fichier `.env` n'est jamais commité).
- Analyse des secrets et protection au push activées.
- Analyse du code avec CodeQL et alertes Dependabot activées.

Le détail des mesures est décrit dans [docs/SECURITE-FORGE.md](docs/SECURITE-FORGE.md).
