# E-Bank — Parcours de demande de credit (Microservices, Keycloak, Kafka, MCP)

Application E-Bank basee sur **Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.3, Spring AI 2.0.1 (MCP), Apache Kafka, Keycloak 26 et Angular 21**.

Ce depot complete l'application E-Bank initiale (tag `part-1-ebank`) avec un parcours securise de demande de credit, deux canaux de depot (Angular et Telegram via MCP), la messagerie asynchrone Kafka, la securite OAuth2/OIDC avec Keycloak, ainsi que deux extensions : **Suivi des demandes via Telegram** et **Journal d'audit**.

## Schema d'architecture

```mermaid
flowchart LR
    Client["Client (Navigateur)"] -->|"OIDC Login (PKCE)"| Keycloak["Keycloak :8080\nRealm: ebank"]
    Advisor["Conseiller (Navigateur)"] -->|"OIDC Login (PKCE)"| Keycloak

    Client -->|"Angular :4200\nBearer JWT"| Gateway["API Gateway :9999\n(Eureka Dynamic Routes)"]
    Advisor -->|"Angular :4200\nBearer JWT"| Gateway

    TelegramUser["Client Telegram"] -->|"Chat /link, depot, suivi"| Bot["ebank-bot :8058\nSpring AI + Telegram"]
    Bot -->|"MCP Streamable HTTP\n/mcp"| Credit["credit-service :8059\nH2 + OAuth2 Resource Server"]

    Gateway --> Credit
    Gateway --> Notif["notification-service :8060\nH2 + OAuth2 Resource Server"]
    Gateway --> Audit["audit-service :8061\nH2 + OAuth2 Resource Server"]
    Gateway --> Ebank["ebank-service :8057"]
    Gateway --> Customer["customer-service :8056"]

    Credit -.->|"Validation JWKS"| Keycloak
    Notif -.->|"Validation JWKS"| Keycloak
    Audit -.->|"Validation JWKS"| Keycloak

    Credit -->|"AFTER_COMMIT\nTopic: credit-events\nKey: reference"| Kafka["Apache Kafka :9092"]
    Kafka -->|"Group: notification-service-group\n(DECIDED, dedup eventId)"| Notif
    Kafka -->|"Group: audit-service-group\n(CREATED + DECIDED)"| Audit

    Eureka["discovery-service :8761"] --- Gateway
    Eureka --- Credit
    Eureka --- Notif
    Eureka --- Audit
    Eureka --- Bot
```

## Services et ports

| Service | Port | Role |
| --- | --- | --- |
| `keycloak` (Docker) | `8080` | Serveur d'identite OIDC/OAuth2 (realm `ebank` importe automatiquement) |
| `broker` (Docker) | `9092` | Broker Apache Kafka (+ Zookeeper) |
| `discovery-service` | `8761` | Annuaire Eureka |
| `gateway-service` | `9999` | API Gateway reactive (routage dynamique Eureka + CORS) |
| `customer-service` | `8056` | Gestion des clients + MCP |
| `ebank-service` | `8057` | Gestion des comptes bancaires + MCP |
| `ebank-bot` | `8058` | Chatbot Telegram / Discord / Web (Spring AI + client MCP) |
| `credit-service` | `8059` | Demandes de credit, tableau de bord conseiller, lien Telegram, serveur MCP, producteur Kafka |
| `notification-service` | `8060` | Consommateur Kafka (decisions), deduplication par `eventId`, API notifications client |
| `audit-service` | `8061` | Extension Journal d'audit : consommateur Kafka independant, historique complet par reference |
| `angular-front` | `4200` | Interface client et conseiller avec connexion Keycloak OIDC |

## Comptes de demonstration (Keycloak)

Le realm `ebank` est charge automatiquement par Docker depuis `keycloak/ebank-realm.json` :

| Utilisateur | Mot de passe | Role | Usage |
| --- | --- | --- | --- |
| `client1` | `1234` | `CLIENT` | Deposer des demandes (Angular + Telegram), consulter ses demandes et notifications |
| `client2` | `1234` | `CLIENT` | Tester le refus d'acces `403` sur les demandes de `client1` |
| `conseiller1` | `1234` | `CONSEILLER` | Traiter les demandes, consulter le tableau de bord et le journal d'audit |
| `admin` | `admin` | Admin Keycloak | Console Keycloak sur `http://localhost:8080` |

## Configuration Kafka

- **Bootstrap server** : `localhost:9092` (surchargeable via `KAFKA_BOOTSTRAP_SERVERS`)
- **Topic** : `credit-events`
- **Cle Kafka** : reference de la demande (ex. `CRD-A1B2C3D4`)
- **Publication** : declenchee uniquement apres commit en base (`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`)
- **Format JSON** :
  - `eventId` (UUID unique utilise pour l'idempotence)
  - `eventType` (`CREATED` ou `DECIDED`)
  - `reference`, `clientId`, `clientName`, `amount`, `durationMonths`, `status`, `channel`, `decisionReason`, `decidedBy`, `occurredAt`
- **Groupes de consommateurs** :
  - `notification-service-group` (`auto-offset-reset=earliest`) : consomme `DECIDED` et cree une notification unique par `eventId`.
  - `audit-service-group` (`auto-offset-reset=earliest`) : consomme `CREATED` et `DECIDED` de maniere independante.

### Commandes utiles Kafka

```bash
docker exec -it broker kafka-console-consumer --bootstrap-server broker:9092 --topic credit-events --from-beginning --property print.key=true
```

Rejouer un evenement existant (copier une ligne JSON depuis le consumer ci-dessus) :

```bash
docker exec -i broker kafka-console-producer --bootstrap-server broker:9092 --topic credit-events --property parse.key=true --property key.separator=:
```

Exemple d'entree a coller (`CLE:JSON`) :

```text
CRD-A1B2C3D4:{"eventId":"...","eventType":"DECIDED","reference":"CRD-A1B2C3D4",...}
```

## Etapes de lancement

### 1. Demarrer Kafka et Keycloak

```bash
docker compose up -d
```

Verifier que Keycloak est pret sur `http://localhost:8080/realms/ebank/.well-known/openid-configuration`.

### 2. Demarrer les microservices dans l'ordre

1. `discovery-service` (`8761`) — attendre que `http://localhost:8761` soit disponible.
2. `customer-service` (`8056`), `ebank-service` (`8057`), `credit-service` (`8059`), `notification-service` (`8060`), `audit-service` (`8061`).
3. `gateway-service` (`9999`).
4. `ebank-bot` (`8058`) avec les variables d'environnement `OPENAI_API_KEY`, `TELEGRAM_API_KEY` et `DISCORD_API_KEY`.

### 3. Demarrer le frontend Angular

```bash
cd angular-front
npm install
npm start
```

Ouvrir `http://localhost:4200`.

## Scenarios a tester

### 1. Depot double canal (Angular + Telegram)
1. Se connecter sur Angular avec `client1` / `1234`.
2. Dans **My Credits**, saisir un montant et une duree, confirmer le depot et noter la reference retournee (`CRD-...`).
3. Cliquer sur **Generate Link Code** puis envoyer `/link <CODE>` au bot Telegram.
4. Sur Telegram, demander un credit avec un montant et une duree ; verifier le recapitulatif, confirmer explicitement et noter la deuxieme reference.
5. Rafraichir **My Credits** dans Angular : les deux demandes (`ANGULAR` et `TELEGRAM`) apparaissent avec le statut `EN_ATTENTE`.

### 2. Interruption Telegram avant confirmation
1. Demarrer une demande de credit sur Telegram, fournir montant et duree.
2. Ne pas confirmer (ou repondre « Non / Annuler »).
3. Verifier dans Angular qu'aucune nouvelle demande n'a ete creee.

### 3. Traitement conseiller et tableau de bord
1. Se deconnecter puis se connecter avec `conseiller1` / `1234`.
2. Ouvrir **Advisor Dashboard** : verifier les deux demandes (`ANGULAR` et `TELEGRAM`) et les compteurs (filtre de periode inclus).
3. Accepter ou refuser la demande issue de Telegram en renseignant un motif.
4. Verifier la mise a jour immediate des compteurs, du delai moyen, et la conservation definitive de la decision.
5. Se reconnecter avec `client1` : verifier le nouveau statut dans **My Credits** et la notification recue dans **My Notifications**.

### 4. Controle d'acces cote serveur (403 Forbidden)
Recuperer les tokens JWT `client1` et `client2` :

```bash
TOKEN_C1=$(curl -s -X POST http://localhost:8080/realms/ebank/protocol/openid-connect/token -d "grant_type=password&client_id=ebank-angular&username=client1&password=1234" | jq -r .access_token)
TOKEN_C2=$(curl -s -X POST http://localhost:8080/realms/ebank/protocol/openid-connect/token -d "grant_type=password&client_id=ebank-angular&username=client2&password=1234" | jq -r .access_token)
```

- `client2` tente de lire la demande de `client1` -> **403 Forbidden** :
  ```bash
  curl -i -H "Authorization: Bearer $TOKEN_C2" http://localhost:9999/CREDIT-SERVICE/api/credits/<REFERENCE_CLIENT1>
  ```
- `client1` tente d'acceder au tableau de bord ou de decider -> **403 Forbidden** :
  ```bash
  curl -i -H "Authorization: Bearer $TOKEN_C1" http://localhost:9999/CREDIT-SERVICE/api/credits/dashboard
  curl -i -X POST -H "Authorization: Bearer $TOKEN_C1" -H "Content-Type: application/json" -d '{"decision":"ACCEPTEE","reason":"test"}' http://localhost:9999/CREDIT-SERVICE/api/credits/<REFERENCE>/decision
  ```

### 5. Resilience Kafka et idempotence des notifications
1. Arreter `notification-service`.
2. En tant que `conseiller1`, traiter une demande `EN_ATTENTE`.
3. Redemarrer `notification-service` : le consommateur rattrape l'evenement et la notification apparait dans l'espace de `client1`.
4. Rejouer exactement le meme evenement JSON (meme `eventId`) dans le topic `credit-events` via `kafka-console-producer`.
5. Verifier qu'aucun doublon n'apparait dans les notifications de `client1`.

### 6. Extensions
- **Suivi des demandes via Telegram** : demander au bot Telegram *« Quel est le statut de mes demandes de credit ? »* ou *« Statut de CRD-XXXX »*. Le bot appelle l'outil MCP et retourne uniquement les demandes du client lie, avec statut et motif.
- **Journal d'audit** : dans **Advisor Dashboard**, cliquer sur **History** sur une demande (ou rechercher par reference dans **Audit Log**) pour consulter l'historique complet `CREATED` -> `DECIDED` consomme independamment depuis Kafka.
