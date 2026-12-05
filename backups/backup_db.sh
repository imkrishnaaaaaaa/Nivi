#!/usr/bin/env bash
# Database backup script for Nivi. Run it before any schema migration.
#
# Usage:
#   SUPABASE_POOLER_HOST=aws-0-<region>.pooler.supabase.com ./backup_db.sh
#
# The host comes from the Supabase dashboard: Connect, Session pooler.
# The password is asked for with hidden typing. It is never a command argument,
# because arguments are saved in the shell history file.
# Needs pg_dump and psql: brew install libpq

set -euo pipefail

PROJECT_REF="isqvbtclykhixguxtlkd"
# The direct host (db.<ref>.supabase.co) has only an IPv6 address, and many home
# networks have no IPv6. The session pooler works over normal IPv4.
DB_HOST="${SUPABASE_POOLER_HOST:-}"
DB_PORT="5432"
DB_NAME="postgres"
DB_USER="postgres.${PROJECT_REF}"

# Homebrew installs libpq without adding it to PATH.
for dir in /opt/homebrew/opt/libpq/bin /usr/local/opt/libpq/bin; do
  [ -d "$dir" ] && PATH="$dir:$PATH"
done

for tool in psql pg_dump; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    echo "ERROR: $tool is not installed. Run: brew install libpq"
    exit 1
  fi
done

if [ -z "$DB_HOST" ]; then
  echo "ERROR: set SUPABASE_POOLER_HOST first (Supabase dashboard, Connect, Session pooler)."
  echo "Example: SUPABASE_POOLER_HOST=aws-0-ap-south-1.pooler.supabase.com ./backup_db.sh"
  exit 1
fi

TIMESTAMP=$(date +%F_%H-%M-%S)
BACKUP_DIR="$(cd "$(dirname "$0")" && pwd)"
SQL_FILE="${BACKUP_DIR}/nivi_backup_${TIMESTAMP}.sql"
CSV_DIR="${BACKUP_DIR}/csv/${TIMESTAMP}"

echo "=== Nivi Database Backup ==="
echo "Project: ${PROJECT_REF}"
echo "Host: ${DB_HOST}"
echo "Timestamp: ${TIMESTAMP}"
echo ""

if [ -z "${SUPABASE_DB_PASSWORD:-}" ]; then
  echo "Enter the Supabase database password (typing is hidden):"
  read -rs SUPABASE_DB_PASSWORD
  echo ""
fi
if [ -z "${SUPABASE_DB_PASSWORD}" ]; then
  echo "ERROR: Password required"
  exit 1
fi
export PGPASSWORD="${SUPABASE_DB_PASSWORD}"
PSQL=(psql -h "${DB_HOST}" -p "${DB_PORT}" -U "${DB_USER}" -d "${DB_NAME}" -v ON_ERROR_STOP=1)

echo "1. Testing connection..."
# The real error is shown, so a wrong password, host or network can be told apart.
"${PSQL[@]}" -c "SELECT 1" >/dev/null

echo "2. Full SQL dump (schema + data)..."
pg_dump -h "${DB_HOST}" -p "${DB_PORT}" -U "${DB_USER}" -d "${DB_NAME}" \
  --no-password --format=plain > "${SQL_FILE}"
echo "   Saved: ${SQL_FILE}"
echo "   Size: $(du -h "${SQL_FILE}" | cut -f1)"

echo "3. CSV export per table..."
mkdir -p "${CSV_DIR}"
TABLES=(books categories sources payment_modes expenses budgets autopay ingest_keys notifications)
for TABLE in "${TABLES[@]}"; do
  echo "   Exporting ${TABLE}..."
  "${PSQL[@]}" -c "\copy (SELECT * FROM public.${TABLE}) TO '${CSV_DIR}/${TABLE}.csv' WITH CSV HEADER"
done
echo "   CSV files in: ${CSV_DIR}"

echo "4. Verifying backup..."
TABLE_COUNT=$("${PSQL[@]}" -t -c "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public';")
EXPENSE_COUNT=$("${PSQL[@]}" -t -c "SELECT count(*) FROM public.expenses;")
echo "   Tables in DB: ${TABLE_COUNT}"
echo "   Expenses in DB: ${EXPENSE_COUNT}"
echo "   Expense rows in CSV: $(( $(wc -l < "${CSV_DIR}/expenses.csv") - 1 ))"

echo ""
echo "=== Backup Complete ==="
echo "SQL: ${SQL_FILE}"
echo "CSV: ${CSV_DIR}/"
echo ""
echo "These files hold all your data. They stay out of git (.gitignore covers *.csv and backups/*.sql)."
