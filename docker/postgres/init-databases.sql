-- Execute automatiquement par PostgreSQL au PREMIER demarrage (volume vide) :
-- une base par microservice (les tables sont creees ensuite par Hibernate, ddl-auto: update).
CREATE DATABASE user_db;
CREATE DATABASE property_db;
CREATE DATABASE listing_db;
CREATE DATABASE booking_db;
CREATE DATABASE payment_db;
CREATE DATABASE review_db;
CREATE DATABASE notification_db;
