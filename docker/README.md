# Deploiement avec Docker

Toute l'application (PostgreSQL, Eureka, gateway, 7 services metier, interface web) demarre avec une seule commande.

## Prerequis
- Docker Desktop (Windows/Mac) ou Docker Engine + plugin Compose (Linux)
- Environ 6 Go de memoire disponibles pour Docker (11 conteneurs)

## Lancement
```bash
cp .env.example .env        # Windows PowerShell : Copy-Item .env.example .env
# editer .env : DB_PASSWORD, JWT_SECRET (32 caracteres minimum), ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up --build -d
```
La premiere construction telecharge les dependances Maven (quelques minutes). Ensuite :
- Interface web : http://localhost:8090
- API (gateway) : http://localhost:8080

Les conteneurs demarrent dans l'ordre (base de donnees et annuaire d'abord, puis les services, enfin l'interface) grace aux `healthcheck` et `depends_on`. Compter 1 a 2 minutes avant que tout soit pret.

## Commandes utiles
| Action | Commande |
|---|---|
| Etat des conteneurs | `docker compose ps` |
| Journaux d'un service | `docker compose logs -f user-service` |
| Arret (donnees conservees) | `docker compose down` |
| Arret + suppression des donnees | `docker compose down -v` |
| Reconstruire un service | `docker compose up --build -d booking-service` |

## Architecture
- Un seul `docker/Dockerfile` parametre par `MODULE` construit les 10 modules en deux etapes (Maven compile, image Java 21 minimale execute) ; le service tourne sans droits root.
- Reseau interne `interne` : seuls les ports 8080 (gateway) et 8090 (web-ui) sont publies. PostgreSQL, Eureka et les services ne sont pas accessibles de l'exterieur.
- Volumes : `pgdata` (donnees PostgreSQL) et `uploads` (photos envoyees depuis l'appareil).
- Les 7 bases sont creees au premier demarrage par `docker/postgres/init-databases.sql`. Ce script ne s'execute que sur un volume vide.
- La configuration des services est surchargee par des variables d'environnement (adresse d'Eureka, URL de la base, URL de la gateway) : le code et les `application.yml` ne changent pas, ils continuent de fonctionner en local avec IntelliJ.
- Aucun secret dans le depot : `.env` est ignore par Git, seul `.env.example` (sans valeurs) est versionne.

## Depannage
- `Renseignez DB_PASSWORD...` : le fichier `.env` est absent ou incomplet.
- Une page « Oups » juste apres le demarrage : un service n'est pas encore enregistre dans Eureka, attendre une minute.
- Mot de passe PostgreSQL change apres le premier lancement : il est fige dans le volume, faire `docker compose down -v`.
