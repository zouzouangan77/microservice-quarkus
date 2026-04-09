# Microservices Quarkus

Architecture microservices avec Quarkus, PostgreSQL (database per service), Kafka pour les evenements, JWT pour la securite.

## Structure

- api-gateway (port 8080)
- auth-service (port 8081)
- user-service (port 8082)
- order-service (port 8083)
- product-service (port 8084)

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
