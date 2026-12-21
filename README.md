# E-Bank — microservices, Keycloak, crédit et chatbot MCP

## Architecture (état actuel)

| Service | Port | Rôle |
|---|---|---|
| Keycloak (Docker) | 8180 | Authentification OpenID Connect, rôles `CLIENT` / `CONSEILLER` |
| discovery-service | 8761 | Eureka |
| gateway-service | 9999 | Point d'entrée unique, vérifie le token JWT et les rôles (comptes, clients et chatbot : CONSEILLER), CORS |
| customer-service | 8056 | Clients (+ serveur MCP) |
| ebank-service | 8057 | Comptes bancaires (+ serveur MCP) |
| credit-service | 8059 | Demandes de crédit, base H2 propre (`~/ebank-data/credit-db`), serveur MCP |
| ebank-bot | 8058 | Agent Spring AI (client MCP), Telegram, Discord, `/chat` |
| Ollama | 11434 | Modèle de langage local (qwen3-vl:4b-instruct) utilisé par ebank-bot |
| angular-front | 4200 | Interface web |

Les deux parcours de dépôt arrivent dans **le même** `CreditRequestService` (mêmes règles de validation) :

- **Angular** → gateway (token Keycloak) → `POST /credit-requests` → le `customerId` est lu dans le token.
- **Telegram** → ebank-bot → outil MCP `deposerDemandeCredit` → le `customerId` vient de la liaison Telegram.
  Le `chatId` est injecté par le code Java du bot (`TelegramToolGuard`), jamais par le LLM,
  et l'outil n'est exécuté que si le dernier message du client est une confirmation explicite (« Je confirme »).

Les endpoints `/mcp` et `/internal/**` ne sont pas accessibles via la gateway.

## 1. Infrastructure : Keycloak (Docker) et Ollama

### Keycloak dans Docker
```powershell
cd D:\ebank-ms-app
docker compose up -d
```
Le realm `ebank` (`keycloak/ebank-realm.json`) est importé au démarrage du conteneur.
Console d'administration : http://localhost:8180 (admin / admin).
Après une modification du fichier de realm : `docker compose down` puis `docker compose up -d`.

### Ollama (modèle d'IA local, sans clé API)
1. Installer Ollama pour Windows : https://ollama.com/download
2. (Optionnel) garder les modèles sur D: : `setx OLLAMA_MODELS D:\ollama\models`, puis redémarrer Ollama.
3. Télécharger le modèle (≈ 3,3 Go, gère les outils et les images) : `ollama pull qwen3-vl:4b-instruct`
4. Vérifier : `ollama run qwen3-vl:4b-instruct "dis bonjour"`

ebank-bot utilise Ollama (`spring.ai.model.chat=ollama`). Pour revenir à OpenAI :
`spring.ai.model.chat=openai` dans `ebank-bot/src/main/resources/application.properties` et une clé valide dans `secrets.properties`.
Alternative plus légère, sans images : `qwen2.5:3b`.

### Comptes de démonstration (données fictives)

| Utilisateur | Mot de passe | Rôle | customerId |
|---|---|---|---|
| mohamed | 1234 | CLIENT | 1 |
| imane | 1234 | CLIENT | 2 |
| conseiller | 1234 | CONSEILLER | — |

Le `customerId` est un attribut utilisateur Keycloak, ajouté au token par un mapper du client `ebank-angular`.

## 2. Lancement

Dans IntelliJ, si `credit-service` n'apparaît pas dans le panneau Maven : clic droit sur `credit-service/pom.xml` → **Add as Maven Project**.

Ordre de démarrage : **Docker (Keycloak) + Ollama → discovery → customer-service → ebank-service → credit-service → gateway → ebank-bot**.
(ebank-bot se connecte aux serveurs MCP au démarrage : credit-service doit déjà tourner.)

Les tokens Telegram/Discord (et la clé OpenAI si utilisée) sont dans `ebank-bot/src/main/resources/secrets.properties`
(non versionné, voir `secrets.properties.example`).

Front :
```powershell
cd D:\ebank-ms-app\angular-front
npm install
npm start
```
puis http://localhost:4200 (redirection vers la page de connexion Keycloak).

## 3. Scénarios à tester

1. **Dépôt Angular** — connecté en `mohamed` : Crédit → Nouvelle demande → montant + durée → Continuer → Confirmer.
   La référence `CR-AAAAMMJJ-XXXXXX` s'affiche, statut « En attente ».
2. **Liaison Telegram** — connecté en `mohamed` : Crédit → Lier Telegram → Générer un code,
   puis envoyer `/lier CODE` au bot Telegram, puis « Vérifier ».
3. **Dépôt Telegram** — écrire au bot : « je veux un crédit de 80000 DH sur 48 mois ».
   Le bot récapitule et attend « Je confirme ». Après confirmation, il renvoie la référence.
4. **Échange interrompu** — demander un crédit au bot, puis ne pas confirmer (ou répondre « non »).
   Aucune demande n'apparaît dans « Mes demandes ».
5. **Conseiller** — connecté en `conseiller` : Demandes de crédit → les deux demandes de `mohamed` (canaux Angular et Telegram)
   → saisir un motif → Accepter ou Refuser. Une demande traitée ne peut plus être modifiée (HTTP 409).
6. **Espace client** — reconnecté en `mohamed` : « Mes demandes » affiche la décision et le motif.

### Contrôles d'accès côté serveur (PowerShell)

```powershell
function Get-Token($user) {
  (Invoke-RestMethod -Method Post http://localhost:8180/realms/ebank/protocol/openid-connect/token `
    -Body @{ grant_type="password"; client_id="ebank-angular"; username=$user; password="1234" }).access_token
}
$imane = Get-Token "imane"
$ref = "CR-..."   # référence d'une demande de mohamed

# Un autre client ne peut pas consulter la demande -> 403
Invoke-RestMethod "http://localhost:9999/CREDIT-SERVICE/credit-requests/$ref" -Headers @{ Authorization = "Bearer $imane" }

# Un client ne peut pas voir toutes les demandes ni décider -> 403
Invoke-RestMethod "http://localhost:9999/CREDIT-SERVICE/credit-requests" -Headers @{ Authorization = "Bearer $imane" }
Invoke-RestMethod -Method Put "http://localhost:9999/CREDIT-SERVICE/credit-requests/$ref/decision" `
  -Headers @{ Authorization = "Bearer $imane" } -ContentType "application/json" -Body '{"decision":"ACCEPTEE","reason":"test"}'

# Un client ne peut pas voir les comptes ni les clients de la banque -> 403 (gateway)
Invoke-RestMethod "http://localhost:9999/EBANK-SERVICE/accounts" -Headers @{ Authorization = "Bearer $imane" }

# Sans token -> 401 (refusé par la gateway)
Invoke-RestMethod "http://localhost:9999/CREDIT-SERVICE/credit-requests/me"
```

## API credit-service (via la gateway : `http://localhost:9999/CREDIT-SERVICE`)

| Méthode | Chemin | Rôle | Description |
|---|---|---|---|
| POST | `/credit-requests` | CLIENT | Dépôt `{amount, durationMonths}` |
| GET | `/credit-requests/me` | CLIENT | Mes demandes |
| GET | `/credit-requests?status=&from=&to=` | CONSEILLER | Toutes les demandes (filtres) |
| GET | `/credit-requests/{reference}` | CLIENT (propriétaire) / CONSEILLER | Détail |
| PUT | `/credit-requests/{reference}/decision` | CONSEILLER | `{decision: ACCEPTEE/REFUSEE, reason}` |
| POST | `/telegram/link-code` | CLIENT | Code de liaison (10 min, usage unique) |
| GET / DELETE | `/telegram/link` | CLIENT | Statut / suppression de la liaison |

Outils MCP (appelés par ebank-bot uniquement) : `verifierCompteTelegram`, `deposerDemandeCredit`.

## À venir

Tableau de bord conseiller (indicateurs, délai moyen), opérations bancaires + Kafka Streams, extension, schéma d'architecture.
