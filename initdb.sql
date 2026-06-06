-- When POSTGRES_USER=dev_user and POSTGRES_DB=agent_db are set in docker-compose,
-- PostgreSQL automatically creates the user and database on first init.
-- This script only needs to ensure proper privileges.

-- Grant all privileges on 'agent_db' database to 'dev_user'
GRANT ALL PRIVILEGES ON DATABASE agent_db TO dev_user;

