#!/usr/bin/env bash
# Starts the whole VoyageCraft platform on Linux / GitHub Codespaces (same order as deploy.ps1).
# Usage: bash start-all.sh      Stop: bash start-all.sh stop      CRUD test: bash start-all.sh test
set -u
cd "$(dirname "$0")"
LOGS=logs; mkdir -p "$LOGS"

stop_all() { pkill -f 'voyagecraft|-1.0.0.jar' 2>/dev/null; echo "Stopped."; }
if [ "${1:-}" = "stop" ]; then stop_all; exit 0; fi

if [ "${1:-}" = "test" ]; then
  newman run postman/VoyageCraft-CRUD.postman_collection.json
  exit $?
fi

for m in eureka-server auth-service api-gateway package-service payment-service booking-service; do
  if [ ! -f "$m/target/$m-1.0.0.jar" ]; then echo "Building jars..."; mvn -B -q clean package -DskipTests || exit 1; break; fi
done

stop_all >/dev/null
start() { nohup java -Dserver.port="$2" -jar "$1/target/$1-1.0.0.jar" > "$LOGS/$3.log" 2>&1 & }
wait_port() { for _ in $(seq 1 90); do (echo > "/dev/tcp/localhost/$1") 2>/dev/null && return 0; sleep 2; done; echo "Port $1 did not open, see $LOGS/"; }

echo "Starting Eureka...";            start eureka-server 8761 eureka-server; wait_port 8761
echo "Starting auth, payment, package..."
start auth-service 8085 auth-service
start payment-service 8083 payment-service
start package-service 8081 package-service-1; wait_port 8081
start package-service 8091 package-service-2
echo "Starting booking and gateway..."
start booking-service 8082 booking-service
start api-gateway 8080 api-gateway
for p in 8085 8083 8091 8082 8080; do wait_port "$p"; done

echo
echo "VoyageCraft is running. Open the PORTS tab: 8080 = portal, 8761 = Eureka."
echo "Wait ~20 s for Eureka registration. CRUD test: bash start-all.sh test   Stop: bash start-all.sh stop"
