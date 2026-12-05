-- Script d'initialisation de la base PostgreSQL pour StationMeteo-Backend
-- A executer en tant qu'administrateur PostgreSQL (postgres) :
--   psql -U postgres -f scripts/init_db.sql
--
-- Remplacez 'stationmeteo_pwd' par le mot de passe choisi et reportez-le dans
-- src/main/resources/application-local.properties (fichier non versionne).

DO
$$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'stationmeteo') THEN
        CREATE ROLE stationmeteo WITH LOGIN PASSWORD 'stationmeteo_pwd';
    END IF;
END
$$;

SELECT 'CREATE DATABASE stationmeteo OWNER stationmeteo'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'stationmeteo')\gexec

GRANT ALL PRIVILEGES ON DATABASE stationmeteo TO stationmeteo;
