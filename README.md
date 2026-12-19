# Location de vacances - Microservices

Application web de gestion d'agences de location de vacances, construite sur une architecture microservices
(Spring Boot, Spring Cloud, PostgreSQL). Projet d'Architecture logicielle - ENSA Agadir.

## Fonctionnalites
- Visiteurs : recherche d'annonces (ville, dates, voyageurs, equipements), fiche detaillee avec photos et avis.
- Clients : inscription, reservation avec paiement simule, suivi des reservations, des sejours et des notifications.
- Agents : gestion des logements, des photos, des annonces (brouillon, publication, tarifs saisonniers) et des sejours de leur agence.
- Proprietaires : consultation de leurs logements, reservations, sejours et avis.
- Administrateur : agences, proprietaires, equipements, utilisateurs et tableau de bord global.

## Architecture
| Module | Port | Base | Role |
|---|---|---|---|
| discovery-server | 8761 | - | Annuaire des services (Eureka) |
| api-gateway | 8080 | - | Point d'entree unique : routage, verification du jeton JWT, controle des roles |
| user-service | 8081 | user_db | Comptes, authentification, profils |
| property-service | 8082 | property_db | Agences, proprietaires, logements, equipements, photos |
| listing-service | 8083 | listing_db | Annonces, periodes d'ouverture, tarifs |
| booking-service | 8084 | booking_db | Reservations et sejours |
| payment-service | 8085 | payment_db | Paiements (simules) |
| review-service | 8086 | review_db | Avis des voyageurs |
| notification-service | 8087 | notification_db | Notifications |
| web-ui | 8090 | - | Interface web (Spring MVC + Thymeleaf), ne parle qu'a la gateway |

Une base PostgreSQL par service. Les services se decouvrent via Eureka et communiquent en REST.
Schemas et diagrammes UML : `docs/uml/`.

## Lancement avec Docker (recommande)
Prerequis : Docker Desktop, environ 6 Go de memoire.
```bash
cp .env.example .env     # Windows PowerShell : Copy-Item .env.example .env
# renseigner DB_PASSWORD, JWT_SECRET (32 caracteres minimum), ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up --build -d
```
Interface : http://localhost:8090 - API : http://localhost:8080. Details dans `docker/README.md`.

## Lancement en local (developpement)
Prerequis : JDK 21, PostgreSQL (7 bases creees, voir `docker/postgres/init-databases.sql`).
Variables d'environnement : `DB_PASSWORD` (services), `JWT_SECRET` (gateway et user-service, meme valeur),
`ADMIN_EMAIL` et `ADMIN_PASSWORD` (user-service). Ordre de demarrage : discovery-server, api-gateway,
les 7 services, puis web-ui. Chaque module se lance avec `./mvnw spring-boot:run`.

## Tests de l'API
Collection Postman (176 requetes) : `docs/postman/Location-vacances.postman_collection.json`.

## Securite
- Authentification par jeton JWT (HS256) signe par user-service et verifie par la gateway.
- Roles : ADMIN, AGENT, PROPRIETAIRE, CLIENT, appliques a la gateway.
- Aucun secret dans le depot : les valeurs sensibles viennent de variables d'environnement (`.env` ignore par Git).
- Le numero de carte du paiement simule n'est jamais enregistre.
- Avec Docker, seuls les ports 8080 et 8090 sont exposes.

## Limites connues
Services non repliques, pas de HTTPS, paiement simule, pas de sauvegarde automatique des volumes,
tests automatises limites.
