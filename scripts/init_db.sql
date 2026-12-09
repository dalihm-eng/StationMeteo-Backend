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
