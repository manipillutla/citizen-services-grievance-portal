-- Run once as the PostgreSQL superuser to create the local development database.
-- Replace the password, and use the same value for DB_PASSWORD when starting the backend.
CREATE USER grievance_app WITH PASSWORD 'choose-a-local-password';
CREATE DATABASE grievance_portal OWNER grievance_app;
