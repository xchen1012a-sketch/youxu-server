#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${DB_PASSWORD:?请先设置 DB_PASSWORD}"
mvn package
exec java -jar youxu-server/target/youxu-server.jar --spring.profiles.active=local --server.address=127.0.0.1
