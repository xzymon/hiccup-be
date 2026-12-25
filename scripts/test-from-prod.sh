#!/usr/bin/env bash
# Tworzy albo odświeża TEST: ta sama wersja aplikacji i kopia bazy z PROD. Opis: TEST.md
# Z PROD tylko czyta. Dotychczasowe dane TEST zastępuje kopią.
set -euo pipefail
cd "$(dirname "$0")/.."

prod() { docker compose -f compose.prod.yaml "$@"; }
tst() { docker compose -f compose.test.yaml "$@"; }
die() { echo "BŁĄD: $*" >&2; exit 1; }

app=$(prod ps -aq app)
[[ -n $app && -n $(prod ps -q --status running postgres) ]] || die "PROD nie działa. Uruchom go wg PROD.md."

dump=$(mktemp)
trap 'rm -f "$dump"' EXIT
echo "1/4 Kopia bazy PROD"
prod exec -T postgres pg_dump -U hiccup hiccup > "$dump"
grep -q 'PostgreSQL database dump complete' "$dump" || die "niepełna kopia bazy PROD"

echo "2/4 Obraz: ta sama wersja co na PROD"
docker tag "$(docker inspect -f '{{.Image}}' "$app")" hiccup-backend:test

echo "3/4 Wczytanie kopii do TEST"
tst stop app
tst up -d --wait postgres
tst exec -T postgres dropdb -U hiccup --force --if-exists hiccup
tst exec -T postgres createdb -U hiccup hiccup
tst exec -T postgres psql -U hiccup -q -v ON_ERROR_STOP=1 hiccup < "$dump" >/dev/null

echo "4/4 Start aplikacji TEST"
tst up -d --wait
echo "Gotowe: http://localhost:8097/api"
