# Décisions de conception

Ce fichier trace les choix faits pendant le développement de l'API lorsqu'ils s'écartent du
diagramme de classes (`agripartage_classes.mmd`) ou précisent une règle de gestion ambiguë.
Chaque décision indique la fiche procédure concernée.

## D1 — Le taux horaire du chauffeur est figé dans le bon de travail (F05, F08)

**Contexte.** Le montant d'un bon avec chauffeur vaut `heures du chauffeur × son taux horaire`.
Le taux d'un salarié peut être modifié (`PATCH /api/salaries/{id}/taux-horaire`). Si le bon lisait
toujours le taux *actuel* du salarié, recalculer une facture passée donnerait un montant différent
de celui facturé, ce que la trésorière refuse (« recalculer avec les valeurs de l'époque »).

**Décision.** Au moment où un chauffeur est affecté à un bon, le bon recopie son taux horaire dans
un attribut `tauxHoraireChauffeur`. Le calcul de `montantHT()` utilise ce taux recopié.

**Conséquences.**
- Ajout de l'attribut `tauxHoraireChauffeur` (`BigDecimal`, 0..1) à `BonDeTravail`, absent du diagramme initial.
- Modifier le taux d'un salarié n'a d'effet que sur les bons saisis **après** la modification.
- Même principe que les tarifs annuels (F03) : on ne réécrit jamais l'historique.

## D2 — Le code est rangé par fonctionnalité, pas par couche (toutes les fiches)

**Contexte.** Le sujet (§3.1) demande de placer toutes les classes du modèle dans
`fr.lns.agripartage.model` et les énumérations dans `fr.lns.agripartage.model.enums`. Avec ce
rangement *par couche*, le code d'une même fonctionnalité est éparpillé dans cinq dossiers
(`model`, `model.enums`, `repository`, `service`, `web.dto`, `web`) : pour modifier les catégories,
il faut ouvrir cinq dossiers et chaque nouvelle fiche touche tous les dossiers à la fois, ce qui
multiplie les conflits entre les deux développeurs.

**Décision.** Chaque fonctionnalité a son propre paquetage, qui contient tout ce qui la concerne :
entité, énumérations, repository, service, contrôleur et DTO.

```
fr.lns.agripartage
├── commun/        configuration (CORS, OpenAPI), GestionErreurs, RessourceIntrouvableException
├── exploitation/  Exploitation, Agriculteur, FormeJuridique, repositories, service, contrôleur, DTO
├── categorie/     Categorie, Tarif, UniteFacturation, repository, service, contrôleur, DTO
├── materiel/      Materiel, Automoteur, OutilAttele, EtatMateriel, repository, service, contrôleurs, DTO
└── salarie/       Salarie, Poste, repository, service, contrôleur, DTO
```

Une classe qui n'a pas d'API propre reste dans le paquetage de la classe qui la gère :
`Agriculteur` dans `exploitation`, `Tarif` dans `categorie`. Les tests sont rangés dans les mêmes
paquetages que le code testé.

**Conséquences.**
- Écart assumé avec le §3.1 du sujet : les classes du modèle ne sont pas dans `model` / `model.enums`.
  Le découpage en couches reste visible dans le **nom** des classes (`…Repository`, `…Service`,
  `…Controller`, `…Dto`) et dans leurs annotations Spring.
- Les fiches procédures (F00 à F11) indiquent les nouveaux chemins.
- Les fiches suivantes créent leur propre dossier : `reservation`, `quota`, `bontravail`, `atelier`,
  `facture`, `securite`.

## D3 — Une intervention ne change pas l'état du matériel (F04, F09)

**Contexte.** La fiche F09 demande de trancher en binôme : une réparation de panne doit-elle passer
le matériel `EN_PANNE` puis `DISPONIBLE` automatiquement ?

**Décision.** Non. L'état du matériel reste piloté par une seule action explicite,
`PATCH /api/materiels/{id}/etat` (F04). Créer une intervention ne le modifie pas.

**Pourquoi.**
- Une intervention est saisie **après** la réparation (fiche d'atelier) : au moment de la saisie,
  le matériel est déjà réparé ; le passer `EN_PANNE` serait faux.
- Un entretien préventif ne rend pas le matériel indisponible pour autant.
- Une seule façon de changer l'état = une seule règle à tester (un matériel `REFORME` ne change plus).

**Conséquence.** L'atelier passe le matériel `EN_PANNE` quand la panne est signalée, puis
`DISPONIBLE` quand la réparation est terminée, avec `PATCH /api/materiels/{id}/etat`.

## D4 — Le site est en Next.js et appelle l'API côté serveur (fiches W00 à W11)

**Contexte.** Le dossier `WEB/` était prévu pour un site PHP. Le binôme préfère Next.js (React et
TypeScript). Il faut aussi choisir qui appelle l'API : le navigateur ou le serveur du site.

**Décision.** Le site est développé avec Next.js 16 (App Router). Seul le serveur Next.js appelle
l'API ; le navigateur ne la contacte jamais directement. Le code est rangé par fonctionnalité,
comme dans l'API (D2).

**Conséquences.**
- L'adresse de l'API et le futur jeton de connexion (F11) ne sont pas exposés au JavaScript du navigateur.
- Le site n'a pas besoin de CORS ; la configuration CORS de l'API reste utile à Swagger UI.
- Les règles de gestion restent dans l'API : le site affiche ses messages d'erreur sans les recopier.
- Les commentaires de l'API qui citent encore un « site PHP » sont à corriger dans la fiche W01.

## D5 — Les heures hors quota sont figées à la confirmation (F07)

**Contexte.** Un quota peut être dépassé par plusieurs réservations. Il faut savoir laquelle porte les
heures en trop, et ce qui se passe si l'une d'elles est annulée.

**Décision.** Les heures hors quota d'une réservation sont calculées quand elle est confirmée, dans
l'ordre des confirmations, puis conservées. Les heures consommées et restantes du quota sont, elles,
recalculées à chaque lecture à partir des réservations confirmées.

**Conséquences.**
- Annuler une réservation rend ses heures au quota et remet ses heures hors quota à zéro, mais ne modifie
  pas les heures hors quota des autres réservations déjà confirmées.
- Un quota défini après coup ne reprend pas les réservations déjà confirmées : il faut définir les quotas
  de l'année avant les premières réservations.
- Une réservation à cheval sur deux années compte sur l'année de son début.
