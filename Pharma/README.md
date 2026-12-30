# PHARMA - Gestion de pharmacie (prototype académique)
## Démarrage sur Windows
1. Extraire le ZIP dans un dossier où vous pouvez écrire (ne pas écraser un ancien projet).
2. Le projet exige Java 21, Maven et MySQL 8. Sur le poste préparé, le JDK et Maven existants sont réutilisés.
3. Double-cliquer sur **run.cmd**. L'application crée, si nécessaire, une instance de démonstration MySQL 8 isolée dans .local sur 127.0.0.1:33327; il ne modifie pas les bases ni les services existants. L'instance réutilise les binaires Wamp MySQL 8. Si Wamp n'est pas installé ailleurs, définir PHARMA_MYSQL_HOME vers le dossier de MySQL 8. Le premier démarrage initialise les données fictives. Si le fichier config.properties est fourni, il utilise la configuration externe.
4. Comptes exclusivement fictifs :
   - agent / Agent2026!
   - responsable / Resp2026!
   - admin / Admin2026!
   Les mots de passe sont hachés Argon2id; ne pas réutiliser ces mots de passe en production.
5. Dans Eclipse : File > Import > Maven > Existing Maven Projects > dossier Pharma > Finish. Dans Eclipse, Run As > Maven build > javafx:run avec JDK 21 (ou supérieur compatible). Le point d'entrée Maven est ma.pharma.Launcher (qui lance App). Les fichiers FXML sont ouvrables avec Scene Builder.
6. Application Windows : dist/Pharma/Pharma.exe si l'image jpackage est fournie. Démarrer via run.cmd pour utiliser l'instance locale. Garder config.properties hors dépôt et hors ZIP. Pour reconstruire : mvn package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/packaging ; copier target/pharma-1.0.0.jar dans target/packaging puis jpackage --type app-image --name Pharma --input target/packaging --main-jar pharma-1.0.0.jar --main-class ma.pharma.Launcher --dest dist (JDK Windows 21).
## Utilisation
Agent : catalogue, lots, alertes, caisse, tickets. Responsable : fonctions agent + catalogue, fournisseurs, réception, inventaire, rapports. Administrateur : comptes et sauvegardes, pas de vente.
Réception : choisir fournisseur et bon, ajouter les lignes, vérifier et valider. Les dates doivent être strictement futures. Les bons ne sont pas doublonnés, les lots sont uniques par produit.
Caisse : chercher code/nom, ajouter/modifier quantité, voir lots FEFO, valider. Les tickets PDF sont dans tickets/ et peuvent être réimprimés. En cas d'interruption, vérifier l'opération AVANT de retenter. Ne pas ouvrir une nouvelle vente pour un paiement déjà enregistré.
Inventaire : sélectionner un lot, saisir le stock compté et le motif obligatoire. Pour les périmés, enregistrer le nouveau comptage inférieur.
Rapports : période et produit, onglets ventes/mouvements, export PDF.
## Sauvegarde
Une sauvegarde quotidienne est créée au premier démarrage de la journée. Le gestionnaire de comptes peut lancer une sauvegarde supplémentaire depuis PHARMA. Le script backup.ps1 est une alternative si l'exécution PowerShell est autorisée. Pour un déclenchement quotidien, créer une tâche Planificateur Windows quotidienne (par exemple 20h) appelant powershell.exe -NoProfile -File "<chemin>\backup.ps1" avec dossier de démarrage Pharma. Prérequis : instance en fonctionnement, compte Windows autorisé et fichier client.cnf privé. Aucun planificateur système n'est modifié automatiquement.
Restauration de test : ouvrir le client MySQL avec .local/root.cnf, créer une nouvelle base pharma_restore (jamais remplacer pharma), importer le dump dans cette nouvelle base avec le client mysql; comparer les résultats de SELECT produit_id,numero,quantite FROM lot ORDER BY produit_id,numero et SELECT DATE(date_heure),COUNT(*),SUM(total) FROM vente GROUP BY DATE(date_heure). Le dump ne contient pas de CREATE DATABASE. Supprimer la base de test uniquement si vous le souhaitez.
La base locale et les mots de passe générés restent dans .local et config.properties. Sauvegarder les données avant suppression du dossier. Ce projet n'est pas destiné à un usage clinique ni à des ventes réelles.
## Architecture
ma.pharma.App et Launcher : entrée JavaFX ; LoginController/MainController : interface et FXML ; PharmaService : règles métier et autorisations ; Dao : requêtes JDBC préparées ; Db : connexion, transactions ; Domain : modèles ; Password : Argon2id ; Pdf : PDFBox. Scripts SQL et diagrammes dans sql/ et docs/.

