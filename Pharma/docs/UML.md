# UML – Cas d'utilisation
```mermaid
flowchart LR
 A[Agent] --> C((Catalogue et lots))
 A --> V((Préparer et valider vente))
 A --> T((Réimprimer ticket))
 A --> D((Alertes))
 R[Responsable] --> A
 R --> P((Gérer produits et fournisseurs))
 R --> I((Réception et inventaire))
 R --> Q((Rapports))
 X[Administrateur] --> U((Comptes et sauvegardes))
```
## Classes
```mermaid
classDiagram
 class Utilisateur
 class Produit
 class Fournisseur
 class Lot
 class Reception
 class LigneReception
 class Vente
 class LigneVente
 class Mouvement
 Produit "1" --> "*" Lot
 Fournisseur "1" --> "*" Reception
 Utilisateur "1" --> "*" Reception
 Reception "1" --> "*" LigneReception
 Lot "1" --> "*" LigneReception
 Utilisateur "1" --> "*" Vente
 Vente "1" --> "*" LigneVente
 Lot "1" --> "*" LigneVente
 Lot "1" --> "*" Mouvement
 Utilisateur "1" --> "*" Mouvement
 LigneReception "0..1" --> "*" Mouvement
 LigneVente "0..1" --> "*" Mouvement
```
## Séquence d'une vente
```mermaid
sequenceDiagram
 actor Agent
 participant Caisse
 participant Service
 participant DAO
 participant MySQL
 Agent->>Caisse: Valider panier
 Caisse->>Service: sell(panier, token)
 Service->>DAO: Vérifier rôle, début transaction
 DAO->>MySQL: SELECT produit et lots FOR UPDATE (FEFO)
 alt Stock insuffisant
  Service->>MySQL: ROLLBACK
  Service-->>Caisse: Refus du panier complet
 else Stock suffisant
  DAO->>MySQL: Vente, lignes, mouvements, quantités
  Service->>MySQL: COMMIT
  Service-->>Caisse: Ticket et total
  Caisse-->>Agent: Export PDF
 end
```
## Modèle relationnel
Voir sql/install.sql : PK id sur chaque table, FK explicites, prix DECIMAL(12,2), stock non négatif, lot unique (produit, numéro), bon unique (fournisseur, référence).

