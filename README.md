# PHARMA | Gestion de pharmacie

Application de bureau JavaFX pour gérer les produits, les lots, le stock et les ventes d'une pharmacie. Projet académique de génie informatique réalisé par **Zakaria M'AYZOU** (EMSI, 2026–2027).

![Tableau de bord PHARMA](conception/rapport/PHARMA_Overleaf/images/interfaces/preview-dashboard.png)

## Contexte et objectifs

Un produit peut être disponible dans plusieurs lots avec des dates de péremption différentes. PHARMA distingue le stock physique du stock vendable, automatise la sortie des lots selon FEFO (*First Expired, First Out*) et conserve l'historique des mouvements.

### Fonctionnalités

- Connexion sécurisée et droits par rôle.
- Tableau de bord : ruptures, seuils de stock, lots proches de la péremption et lots expirés.
- Catalogue de produits, fournisseurs et réceptions par lot.
- Caisse : panier, calcul du total, sélection FEFO et tickets PDF.
- Inventaire : corrections motivées et traçabilité.
- Rapports de ventes et mouvements, export PDF.
- Administration des comptes et sauvegarde MySQL.

### Profils

| Profil | Accès |
| --- | --- |
| Agent de vente | Tableau de bord, catalogue et lots en lecture, caisse et tickets |
| Responsable | Fonctions agent + gestion des produits, fournisseurs, réception, inventaire et rapports |
| Administrateur | Comptes et sauvegardes, sans opérations de vente |

## Technologies

| Composant | Technologie |
| --- | --- |
| Interface | Java 21, JavaFX 21.0.2, FXML, CSS |
| Architecture | MVC, services métier, DAO |
| Données | MySQL 8, JDBC, requêtes préparées |
| Sécurité | Argon2id (Bouncy Castle), contrôle des rôles |
| Documents | Apache PDFBox |
| Compilation et tests | Maven, JUnit 5, jpackage |

## Démarrage

### Prérequis

- JDK 21, Maven 3.9+ et MySQL 8 (sur Windows, les binaires MySQL fournis par Wampserver peuvent être réutilisés).
- Une connexion Internet lors du premier téléchargement des dépendances Maven.

```powershell
git clone https://github.com/zmayzou/PHARMA.git
cd PHARMA\Pharma
java -version
mvn -version
.\run.cmd
```

Le lancement prépare une instance locale de démonstration isolée sur le port **33327** si nécessaire. Si MySQL n'est pas détecté, renseignez `PHARMA_MYSQL_HOME` avec le chemin du dossier MySQL (contenant `bin/mysqld.exe`). Le projet peut aussi utiliser une base dédiée déjà configurée : copier `config.example.properties` vers `config.properties`, renseigner la connexion et installer le schéma SQL. Ne jamais versionner ce fichier.

Pour lancer depuis Eclipse : **File → Import → Maven → Existing Maven Projects**, choisir le dossier `Pharma`, puis lancer la configuration Maven avec le goal `javafx:run` (JDK 21).

Le [guide technique](Pharma/README.md) décrit les comptes **exclusivement fictifs** de démonstration, la sauvegarde et la restauration. Ne pas réutiliser les identifiants de démonstration en production.

## Architecture et organisation

```text
PHARMA/
├── Pharma/
│   ├── pom.xml
│   ├── src/main/java/ma/pharma/
│   ├── src/main/resources/
│   ├── src/test/
│   ├── sql/install.sql
│   ├── docs/
│   ├── run.cmd
│   └── setup-demo.ps1
└── conception/
    ├── UML/
    ├── cahier-des-charges/PHARMA_Cahier_des_charges_V2.pdf
    ├── PHARMA_Soutenance_PFA.pptx
    └── rapport/PHARMA_Overleaf/
```

Les contrôleurs JavaFX appellent les services métier. Les services contrôlent les rôles et les règles de gestion ; le DAO exécute les requêtes JDBC dans les transactions gérées par Db. Le schéma MySQL conserve les utilisateurs, produits, fournisseurs, lots, réceptions, ventes et mouvements.

## Conception UML et documentation

- [Cahier des charges V2](conception/cahier-des-charges/PHARMA_Cahier_des_charges_V2.pdf)
- [Cas d'utilisation](conception/UML/01_Diagramme_Cas_Utilisation.jpg)
- [Séquence de vente](conception/UML/02_Diagramme_Sequence.jpg)
- [Diagramme de classes métier](conception/UML/03_Diagramme_Classes.jpg)
- [États-transitions d'un lot](conception/UML/04_Diagramme_Etat_Transition.jpg)
- [Présentation PFA](conception/PHARMA_Soutenance_PFA.pptx)
- [Sources du rapport LaTeX](conception/rapport/PHARMA_Overleaf/)
- [Rapport de recette](Pharma/docs/Rapport-tests.md)

## Aperçus

| Connexion | Catalogue |
| --- | --- |
| ![Connexion](conception/rapport/PHARMA_Overleaf/images/interfaces/preview-login.png) | ![Catalogue](conception/rapport/PHARMA_Overleaf/images/interfaces/preview-catalog.png) |

![Caisse PHARMA](conception/rapport/PHARMA_Overleaf/images/interfaces/preview-cash.png)

## Validation

La recette V2 du 30 décembre 2026 sur le poste de démonstration a obtenu 9 tests JUnit réussis, une restauration SQL vérifiée sur une base distincte et 16 chargements de vues répartis par profil. Les dix recherches parmi 5 000 produits fictifs ont atteint un maximum de 11 ms côté service sur le poste testé. Ces résultats ne remplacent pas une recette complète sur un autre environnement.

```powershell
cd Pharma
mvn test
```

Les tests de base nécessitent l'environnement de recette MySQL ; voir le guide technique et le rapport de recette.

## Périmètre et sécurité

Prototype académique utilisant des données fictives. Il ne gère ni dossiers patients, ni prescriptions, ni conseils médicaux, ni remboursements, ni plusieurs officines. Le dépôt exclut les configurations réelles, données MySQL locales, sauvegardes, tickets, binaires et fichiers de compilation. Une mise en service réelle nécessiterait une validation métier, réglementaire et de sécurité.

---

**PHARMA • Java Desktop • EMSI**
