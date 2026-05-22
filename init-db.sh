#!/bin/bash
# init-db.sh - Creates multiple databases and users for the supply chain system
set -e

# Function to create a database with a dedicated user
create_db_and_user() {
    local db=$1
    local user=$2
    local pass=$3

    echo "Creating database '$db' and user '$user'..."

    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
        CREATE USER $user WITH PASSWORD '$pass';
        CREATE DATABASE $db;
        GRANT ALL PRIVILEGES ON DATABASE $db TO $user;
        \c $db
        GRANT ALL ON SCHEMA public TO $user;
        ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO $user;
        ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO $user;
EOSQL

    echo "Database '$db' and user '$user' created successfully."
}

# Create databases for each service
create_db_and_user "orderdb"       "orderuser"       "orderpass"
create_db_and_user "inventorydb"   "inventoryuser"   "inventorypass"
create_db_and_user "notificationdb" "notificationuser" "notificationpass"

echo "All databases initialized successfully."
