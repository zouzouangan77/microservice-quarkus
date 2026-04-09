# Microservices Quarkus

Architecture microservices avec Quarkus, PostgreSQL (database per service), Kafka pour les evenements, JWT pour la securite.

## Structure

- api-gateway (port 8080)
- auth-service (port 8081)
- user-service (port 8082)
- order-service (port 8083)
- product-service (port 8084)

## Architecture complete

### Schema ASCII

```text
        +---------------------------+
        |        Client / UI        |
        |      qa-console:5173      |
        +------------+--------------+
             |
             v
        +---------------------------+
        |       API Gateway         |
        |         :8080             |
        |  /gateway/auth/token      |
        |  /gateway/auth/register   |
        |  /gateway/users           |
        |  /gateway/orders          |
        |  /gateway/products        |
        +-----+-----------+---------+
          |           |
         HTTP sync    |           | JWT verify (public key)
          |           |
     +--------------------+           +--------------------+
     |                                             |
     v                                             v
+---------------------+                    +---------------------+
|    Auth Service     |                    |    User Service     |
|       :8081         |                    |       :8082         |
| /auth/register      |                    | /users              |
| /auth/login         |                    | /users/me           |
| signs JWT (private) |                    | ADMIN/USER policies |
+----------+----------+                    +----------+----------+
       |                                            
       | JWT                                          
       v                                            
   +---------------------+                    +---------------------+
   |    Order Service    |--- Kafka events -->|   Product Service   |
   |       :8083         |  order.created     |       :8084         |
   | /orders             |  order.cancelled   | /products           |
   +----------+----------+                    | /products/categories|
      |                               | stock update        |
      |                               +----------+----------+
      |                                          |
      +-----------------------+------------------+
              |
              v
        +---------------------------+
        |           Kafka           |
        |    broker: 29092/9092     |
        | topics:                   |
        | - order.created           |
        | - order.cancelled         |
        +---------------------------+

Database-per-service:
- auth-db (5433)
- user-db (5434)
- order-db (5435)
- product-db (5436)
- gateway-db (5437)
```

### Sequence de demarrage (ASCII)

```text
[1] Infrastructure
  zookeeper (2181)
    -> kafka (29092 interne / 9092 host)
      -> kafka-init (creation topics)

[2] Bases de donnees (en parallele)
  auth-db (5433)
  user-db (5434)
  order-db (5435)
  product-db (5436)
  gateway-db (5437)

[3] Services metier (apres healthchecks DB + Kafka)
  auth-service (8081)
  user-service (8082)
  order-service (8083)
  product-service (8084)

[4] Point d'entree
  api-gateway (8080)
    -> attend auth/user/order/product

[5] Outils (optionnel)
  kafka-ui (8090)

Commande full dev:
docker compose --profile services --profile tools up -d
```

### Vue d'ensemble

Le systeme suit une architecture microservices Quarkus avec:

- Gateway API en point d'entree unique (BFF simple + proxy HTTP)
- Service d'authentification pour inscription/login et emission JWT
- Services metier separes par domaine (users, orders, products)
- Base de donnees dediee par service (database-per-service)
- Bus d'evenements Kafka pour le flux asynchrone de stock

### Topologie reseau et ports

- Reseau Docker interne: `microservices-net`
- Port expose public principal: `8080` (api-gateway)
- Services internes:
  - `auth-service` : 8081
  - `user-service` : 8082
  - `order-service` : 8083
  - `product-service` : 8084
- Kafka:
  - Interne containers: `kafka:29092`
  - Host local: `localhost:9092`
- PostgreSQL (1 instance par service):
  - auth-db : 5433
  - user-db : 5434
  - order-db : 5435
  - product-db : 5436
  - gateway-db : 5437

### Roles des services

- `api-gateway`
  - Route les appels client vers les services internes
  - Expose les endpoints `/gateway/...`
  - Applique les controles JWT/roles via filtre et annotations
  - Gere CORS pour le front (`qa-console`)

- `auth-service`
  - `POST /auth/register`: creation de compte
  - `POST /auth/login`: emission de JWT signe
  - Stocke les credentials (mot de passe hash Bcrypt)
  - Porte la cle privee JWT

- `user-service`
  - Gestion profils utilisateurs
  - `GET /users` reserve ADMIN
  - Controle d'acces base sur le `subject` JWT

- `order-service`
  - Gestion des commandes
  - Publication d'evenements Kafka:
    - `order.created`
    - `order.cancelled`

- `product-service`
  - Catalogue produits/categories
  - Consultation produits
  - Consommation des evenements de commande pour ajuster le stock

### Securite JWT

- Algorithme asymetrique (cle privee/certificat public)
- Emission token: `auth-service`
- Verification token: `api-gateway`, `user-service`, `order-service`, `product-service`
- Claims utilisees:
  - `sub` : id user
  - `groups` : roles (`USER`, `ADMIN`)
  - claims metier (`email`, `name`, `jti`)

Fichiers cles:

- Privee (signature): `keys/privateKey.pem` (auth-service uniquement)
- Publique (verification): `keys/publicKey.pem` (tous les validateurs)

### Flux synchrone principal (HTTP)

1. Client -> `POST /gateway/auth/register` (inscription)
2. Client -> `POST /gateway/auth/token` (login)
3. Gateway -> Auth Service (`/auth/login`)
4. Auth Service renvoie un JWT
5. Client appelle endpoints proteges via Gateway avec `Authorization: Bearer <token>`
6. Gateway propage vers user/order/product selon la route

### Flux asynchrone (Kafka)

1. Creation/annulation commande dans `order-service`
2. Publication evenement Kafka (`order.created` / `order.cancelled`)
3. Consommation dans `product-service`
4. Mise a jour stock + enregistrement `StockMovement`

### Persistance et isolation donnees

- Une base PostgreSQL par service pour limiter le couplage schema
- Pas de jointure SQL cross-service
- Echange inter-service uniquement via HTTP/Kafka

### Initialisation automatique (seed)

Au demarrage (idempotent):

- `auth-service`: users de login seedes depuis `auth-service/src/main/resources/seed/users.json`
- `user-service`: users/profils seedes depuis `user-service/src/main/resources/seed/users.json`
- `product-service`: categories + produits seedes depuis `product-service/src/main/resources/seed/product-catalog.json`

Comptes par defaut:

- ADMIN: `admin@scalecore.local` / `admin`
- USER: `user@scalecore.local` / `user12345`

### Modes d'execution

- Infra seule (bases + Kafka + Zookeeper): `docker compose up -d`
- Full Docker dev (infra + services + Kafka UI): `docker compose --profile services --profile tools up -d`
- Mode hybride possible: infra Docker + services lances localement avec Maven

### Observabilite et disponibilite

- Health endpoints Quarkus: `/q/health`
- Healthchecks Docker sur infra (db, zookeeper, kafka)
- `kafka-init` cree les topics metier au bootstrap

## Structure Docker locale

- `docker-compose.yml`: base infra interne (reseau, healthchecks, init Kafka)
- `docker-compose.override.yml`: surcharges dev (ports exposes, exemples hot reload)
- `.env`: valeurs locales (non versionnees)
- `.env.example`: template des variables
- `keys/privateKey.pem`: cle privee JWT (auth-service uniquement)
- `keys/publicKey.pem`: cle publique JWT (verif partages)
- `scripts/init-kafka-topics.sh`: creation auto des topics `order.created` et `order.cancelled`
- `scripts/wait-for-it.sh`: attente d'un host:port avant demarrage
- `auth-service/src/main/resources/seed/users.json`: utilisateurs seedes (admin/user)
- `user-service/src/main/resources/seed/users.json`: profils users seedes pour user-service
- `product-service/src/main/resources/seed/product-catalog.json`: categories + produits seedes

## Pre-requis

- Java 21
- Maven 3.9+
- Docker Desktop

## Demarrage infrastructure

```bash
docker compose up -d
```

Services lances:
- Kafka + Zookeeper
- 5 bases PostgreSQL dediees

Kafka UI (optionnel):

```bash
docker compose --profile tools up -d kafka-ui
```

## Mode full Docker dev (infra + services + Kafka UI)

Commande unique:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-dev-stack.ps1
```

Equivalent direct:

```bash
docker compose --profile services --profile tools up -d
```

Arret:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop-dev-stack.ps1
```

Notes:
- Les 5 services Quarkus tournent en `quarkus:dev` dans des conteneurs Maven.
- Le code source local est monte pour hot reload.
- Les cles JWT sont montees depuis `./keys`.
- Les utilisateurs seedes sont charges au demarrage (auth-service et user-service).
- Le catalogue categories/produits est charge depuis le fichier JSON de product-service.

Comptes precharges (demarrage):
- ADMIN: `admin@scalecore.local` / `admin`
- USER: `user@scalecore.local` / `user12345`

## Build

```bash
mvn -B -DskipTests compile
```

## Lancer un service

Exemple pour auth-service:

```bash
mvn -pl auth-service quarkus:dev
```

Sous PowerShell (recommande pour cette workspace):

```powershell
Set-Location auth-service; mvn --% quarkus:dev -Dquarkus.enforceBuildGoal=false
```

## Scripts utilitaires PowerShell

Demarrer les 5 services Quarkus dans des terminaux separes:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-all-services.ps1
```

Arreter les 5 services (ports 8080 a 8084):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop-all-services.ps1
```

Mode simulation (sans arret):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop-all-services.ps1 -DryRun
```

## Flux principal

1. Le client demande un token via gateway: `POST /gateway/auth/token`
2. Le gateway relaie vers `auth-service` sur `POST /auth/login`
3. Auth Service genere le JWT
3. Gateway et services valident le JWT (`@RolesAllowed`)
4. Une creation de commande dans order-service publie `order.created`
5. Product Service consomme `order.created` et met a jour le stock

## Exemple rapide

### 1) Token

```bash
curl -X POST http://localhost:8080/gateway/auth/token \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret123"}'
```

### 2) Liste des produits via gateway

```bash
curl http://localhost:8080/gateway/products \
  -H "Authorization: Bearer <TOKEN>"
```

### 3) Creation de commande via gateway

```bash
curl -X POST http://localhost:8080/gateway/orders \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <TOKEN>" \
  -d '{
    "items": [
      {
        "productId": "11111111-1111-1111-1111-111111111111",
        "productName": "Produit Demo",
        "quantity": 2,
        "unitPrice": 19.99
      }
    ]
  }'
```
