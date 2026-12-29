#!/usr/bin/env bash
# Run only against a fresh, private MySQL instance. Never consume application credentials.
set -euo pipefail
cd "$(dirname "$0")/.."
for tool in mysqld mysql; do
  command -v "$tool" >/dev/null || { echo "Missing MySQL 8 binary: $tool" >&2; exit 1; }
done

umask 077
work=$(mktemp -d /tmp/youxu-sql.XXXXXXXX)
pid=''
cleanup() {
  if [[ -n "$pid" ]] && kill -0 "$pid" 2>/dev/null; then
    kill "$pid"
    wait "$pid" || :
  fi
  rm -r -- "$work"
}
trap cleanup EXIT
export MYSQL_TEST_LOGIN_FILE="$work/no-login-file"
unset MYSQL_PWD MYSQL_HOST MYSQL_TCP_PORT MYSQL_UNIX_PORT
options=(--no-defaults --datadir="$work/data" --socket="$work/mysql.sock"
  --pid-file="$work/mysql.pid" --skip-networking --mysqlx=OFF --secure-file-priv=NULL)
if (( EUID == 0 )); then options+=(--user=root); fi
mysqld "${options[@]}" --initialize-insecure
mysqld "${options[@]}" &
pid=$!
client=(mysql --no-defaults --protocol=SOCKET --socket="$work/mysql.sock"
  -uroot --skip-password --batch --skip-column-names --default-character-set=utf8mb4)
for ((i=0; i<60; i++)); do
  if "${client[@]}" -e 'SELECT 1' >/dev/null 2>&1; then break; fi
  kill -0 "$pid" || exit 1
  sleep 1
done

# Keep the database selected by the script; no hard-coded database name.
result=$({
  cat sql/youxu.sql
  cat <<'SQL'

SELECT IF(
  EXISTS (SELECT 1 FROM system_users WHERE deleted = 0)
  AND EXISTS (SELECT 1 FROM system_menu WHERE deleted = 0)
  AND EXISTS (SELECT 1 FROM infra_file_config WHERE master = 1 AND deleted = 0)
  AND EXISTS (SELECT 1 FROM information_schema.tables
              WHERE table_schema = DATABASE() AND table_name = 'system_workspace_preference'),
  'seed-ok', 'seed-incomplete');
SQL
} | "${client[@]}")
[[ "$result" == 'seed-ok' ]] || { echo 'Missing required schema or seeds' >&2; exit 1; }
if "${client[@]}" < sql/youxu.sql 2>"$work/repeat.err"; then
  echo 'Re-running initialization unexpectedly succeeded' >&2
  exit 1
fi
grep -q '^ERROR 1007 ' "$work/repeat.err" || { echo 'Expected duplicate database error' >&2; exit 1; }
echo 'MySQL initialization, seeds and duplicate database guard passed.'
