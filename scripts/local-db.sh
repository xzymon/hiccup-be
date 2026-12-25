#!/usr/bin/env bash
# Baza dla LOCAL bez kontenera: tymczasowy PostgreSQL na localhost:5477, uruchamiany bez uprawnień roota.
# Ctrl+C zatrzymuje go i usuwa dane. Systemowej usługi postgresql nie używa i nie zmienia.
set -euo pipefail

# Debian i Ubuntu nie dodają programów serwera do PATH.
command -v initdb >/dev/null || PATH="$(ls -d /usr/lib/postgresql/*/bin 2>/dev/null | sort -V | tail -n 1):$PATH"
command -v initdb >/dev/null || { echo "Brak programu initdb: zainstaluj serwer PostgreSQL." >&2; exit 1; }

dir=$(mktemp -d "${TMPDIR:-/tmp}/hiccup-local-db.XXXXXX")
trap 'rm -rf "$dir"' EXIT
trap : INT TERM # sygnał kończy bazę, a skrypt jeszcze sprząta

initdb -D "$dir/data" -U hiccup --auth=trust --encoding=UTF8 --locale=C.UTF-8 >/dev/null
echo 'CREATE DATABASE hiccup' | postgres --single -D "$dir/data" postgres >/dev/null
echo "Baza: localhost:5477 (Ctrl+C zatrzymuje ją i kasuje dane)"
postgres -D "$dir/data" -p 5477 -h 127.0.0.1 -k "$dir" &
pid=$!
while kill -0 "$pid" 2>/dev/null; do
  wait "$pid" || kill -INT "$pid" 2>/dev/null || true
done
