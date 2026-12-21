#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mvn -q compile exec:java -Dexec.args="example.xml $tmp"
test "$(grep -c '<person id=' "$tmp/people.xml")" = 9
test "$(grep -c '<article>' "$tmp/family.html")" = 5
grep -q '<dd>Павел Орлов</dd>' "$tmp/family.html"
grep -q '<dd>Вера Орлова</dd>' "$tmp/family.html"
sed 's/children-number value="3"/children-number value="4"/' example.xml > "$tmp/bad.xml"
if mvn -q exec:java -Dexec.args="$tmp/bad.xml $tmp" >"$tmp/log" 2>&1; then
    echo "Пропущена ошибка в children-number"
    exit 1
fi
grep -q 'P2 children: 4 / 3' "$tmp/log"
echo 'Тесты пройдены'
