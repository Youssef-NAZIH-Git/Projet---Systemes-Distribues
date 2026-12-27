# E-Bank — Demande de crédit (Microservices, Keycloak, Kafka, MCP)

Suite du projet E-Bank (Java 21, Spring Boot 4.1.1, Spring Cloud, Spring AI MCP, Kafka, Keycloak 26 et Angular 21) avec un parcours sécurisé de demande de crédit depuis Angular et Telegram.

## Captures d'écran — Socle obligatoire

### Connexion Keycloak
![Connexion Keycloak](docs/screenshots/01-keycloak-login.png)

### Dépôt depuis Angular et génération du code Telegram
![Dépôt Angular et lien Telegram](docs/screenshots/02-client-angular-deposit.png)

### Dépôt depuis Telegram via MCP (récapitulatif + confirmation)
<img src="docs/screenshots/03-telegram-deposit.jpg" alt="Dépôt Telegram via MCP" width="340" />

### Échange Telegram annulé avant confirmation (aucune demande créée)
<img src="docs/screenshots/04-telegram-cancelled.jpg" alt="Annulation Telegram avant confirmation" width="340" />

### Tableau de bord conseiller et décision
![Tableau de bord conseiller](docs/screenshots/05-advisor-dashboard.png)

### Suivi des statuts côté client
![Statuts côté client](docs/screenshots/06-client-status.png)

### Contrôle d'accès API côté serveur (403 Forbidden)
![Contrôle d'accès 403](docs/screenshots/07-security-403.png)

### Événements Kafka (avec rejeu du même `eventId`) et notifications sans doublon
![Rejeu Kafka](docs/screenshots/08-kafka-replay.png)

![Notifications client sans doublon](docs/screenshots/09-client-notifications.png)

## Captures d'écran — Extensions

### Suivi des demandes via Telegram (MCP)
<img src="docs/screenshots/10-telegram-tracking.jpg" alt="Suivi des demandes via Telegram" width="340" />

### Journal d'audit par référence (consommateur Kafka indépendant)
![Journal d'audit](docs/screenshots/11-audit-log.png)

---

## Architecture de l'application

- **Deux parcours de dépôt** :
  - **Angular (`:4200`)** envoie les requêtes avec le token JWT vers la **Gateway (`:9999`)**, qui route dynamiquement via **Eureka (`:8761`)** vers **`credit-service` (`:8059`)**.
  - **Telegram** passe par **`ebank-bot` (`:8058`)**, qui demande une confirmation explicite puis appelle **`credit-service`** via **MCP** (`/mcp`). Le client lie d'abord son compte Telegram depuis Angular avec un code temporaire (`/link <code>`).
- **Rôle de Keycloak (`:8080`, realm `ebank`)** : gère la connexion OIDC (PKCE) sur Angular et signe les JWT. Les microservices valident les tokens et appliquent les rôles côté serveur (`CLIENT` pour ses propres demandes/notifications, `CONSEILLER` pour traiter les demandes, voir le tableau de bord et consulter l'audit).
- **Échanges Kafka (`:9092`)** : après enregistrement en base (`AFTER_COMMIT`), `credit-service` publie sur le topic `credit-events` (clé = référence de la demande, avec un `eventId` unique) à la création (`CREATED`) et à la décision (`DECIDED`).
  - **`notification-service` (`:8060`)** (`notification-service-group`) lit les événements `DECIDED` et ignore les doublons grâce à `eventId`.
  - **`audit-service` (`:8061`)** (`audit-service-group`) lit tous les événements de façon indépendante pour garder l'historique par référence.

```mermaid
flowchart LR
    Client["Client (Angular :4200)"] -->|OIDC PKCE| Keycloak["Keycloak :8080\nRealm ebank"]
    Conseiller["Conseiller (Angular :4200)"] -->|OIDC PKCE| Keycloak
    Client -->|Bearer JWT| Gateway["API Gateway :9999"]
    Conseiller -->|Bearer JWT| Gateway

    Telegram["Client Telegram"] -->|Chat /link, depot, suivi| Bot["ebank-bot :8058"]
    Bot -->|MCP /mcp| Credit["credit-service :8059"]

    Gateway --> Credit
    Gateway --> Notif["notification-service :8060"]
    Gateway --> Audit["audit-service :8061"]

    Credit -.->|JWKS| Keycloak
    Notif -.->|JWKS| Keycloak
    Audit -.->|JWKS| Keycloak

    Credit -->|AFTER_COMMIT\ncredit-events / key=ref| Kafka["Kafka :9092"]
    Kafka -->|notification-service-group| Notif
    Kafka -->|audit-service-group| Audit
```

## Comptes de démonstration

Le realm `ebank` est importé automatiquement par Docker (`keycloak/ebank-realm.json`) :

| Utilisateur | Mot de passe | Rôle |
| --- | --- | --- |
| `client1` | `1234` | `CLIENT` |
| `client2` | `1234` | `CLIENT` |
| `conseiller1` | `1234` | `CONSEILLER` |
| `admin` | `admin` | Admin Keycloak (`http://localhost:8080`) |

## Lancement

1. Démarrer Kafka et Keycloak :
   ```bash
   docker compose up -d
   ```
2. Lancer `discovery-service` (`8761`).
3. Lancer `customer-service` (`8056`), `ebank-service` (`8057`), `credit-service` (`8059`), `notification-service` (`8060`) et `audit-service` (`8061`).
4. Lancer `gateway-service` (`9999`) et `ebank-bot` (`8058`, avec `OPENAI_API_KEY`, `TELEGRAM_API_KEY`, `DISCORD_API_KEY`).
5. Lancer le front Angular (`http://localhost:4200`) :
   ```bash
   cd angular-front
   npm install
   npm start
   ```

## Configuration Kafka

- Broker : `localhost:9092` (`docker-compose.yml`)
- Topic : `credit-events` (clé = référence, ex. `CRD-82720F29`)
- Groupes : `notification-service-group` et `audit-service-group` (`auto-offset-reset=earliest`)

Lire les événements :
```bash
docker exec -it broker kafka-console-consumer --bootstrap-server broker:9092 --topic credit-events --from-beginning --property print.key=true
```

Rejouer un événement (ligne `CLE<TAB>JSON`) :
```bash
docker exec -i broker kafka-console-producer --bootstrap-server broker:9092 --topic credit-events --property parse.key=true
```

## Scénarios à tester

1. **Double canal** : se connecter avec `client1`, déposer une demande sur Angular, lier Telegram avec `/link <code>`, puis déposer une deuxième demande sur Telegram après confirmation. Vérifier les deux demandes dans Angular.
2. **Annulation Telegram** : lancer une demande sur Telegram et répondre `annuler` au récapitulatif. Vérifier qu'aucune demande n'est créée.
3. **Décision et tableau de bord** : se connecter avec `conseiller1`, traiter la demande Telegram avec un motif, puis vérifier la mise à jour du tableau de bord (compteurs + délai moyen + filtre période) et du statut côté `client1`.
4. **Sécurité (`403`)** : vérifier que `client2` ne peut pas consulter une demande de `client1` et que `client1` ne peut pas accéder au tableau de bord ni prendre de décision.
5. **Résilience et idempotence Kafka** : arrêter `notification-service`, traiter une demande, le redémarrer pour vérifier la réception, puis rejouer le même événement dans `credit-events` et vérifier l'absence de doublon.
6. **Extensions** : demander le statut des demandes directement sur Telegram, et consulter l'historique `CREATED` / `DECIDED` par référence dans le journal d'audit côté conseiller.
