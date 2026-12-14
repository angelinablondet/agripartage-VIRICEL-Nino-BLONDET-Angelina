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
