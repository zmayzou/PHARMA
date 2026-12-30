# Rapport de recette PHARMA – 30/12/2026
Windows, JDK 21, JavaFX 21.0.2, MySQL 8.4.7.
- T01 PASS : accès agent refusé en inventaire, admin refusé en vente, compte inactif refusé.
- T02 PASS : +10 boîtes, bon doublon bloqué, idempotence et conflit de date.
- T03 PASS : aujourd'hui non vendable, J+30 alerte, J+31 vendable.
- T04 PASS : FEFO A ×3, B ×2, total 125 MAD, physique 8, vendable 6, seuil 6; ticket PDF généré.
- T05 PASS : panier insuffisant rejeté, aucun stock ni ticket changé.
- T06 PASS : retrait de 2 boîtes expirées; vendable inchangé, auteur et motif présents.
- T07 PASS : sauvegarde mysqldump restaurée sur une base de recette distincte; lots et totaux identiques.
- T08 PASS : 10 recherches sur 5 000 produits fictifs, maximum mesuré 14 ms côté service.
- Argon2id : hachage salé, vérification et rejet des mots de passe incorrects.
- UI : chargement FXML et 16 vues par profil (5 agent, 9 responsable, 2 admin) réussi.
- Windows : compilation Maven, image jpackage et fenêtre de connexion vérifiées.
8 tests JUnit métier/mot de passe + 1 test UI réussis, zéro erreur ; T07 vérifié séparément. Limites : pas de recette manuelle de chaque clic, de panne réseau réelle pendant COMMIT ou de test sur un autre poste. Démarrage Java vérifié avec l'instance isolée existante; l'initialisation neuve avait été effectuée via le script de préparation. Prototype académique.


## Refonte UI V2 – 30/12/2026
- Navigation latérale, badges, tableau de bord, caisse avec récapitulatif et connexion asynchrone. Transitions de page de 125 ms (opacité et translation de 3 px), aucune dépendance supplémentaire.
- Nouvelle exécution : 9 tests JUnit, zéro échec et zéro erreur ; T07 restauration identique ; T08 dix recherches, maximum mesuré 11 ms sur ce poste.
- 16 vues chargées et mises en page avec le CSS, aperçus JavaFX de connexion, caisse, catalogue et tableau de bord vérifiés. Aucun changement aux tables, DAO ni règles de transactions de vente et réception.

## Correctif sauvegarde – 30/12/2026
Option database retirée de la section [client] utilisée par mysqldump. Sauvegarde SQL réelle de la base PHARMA créée et marqueur de fin vérifié. Les scripts d'installation et les sources Java sont corrigés.
