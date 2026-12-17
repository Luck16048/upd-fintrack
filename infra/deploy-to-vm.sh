#!/usr/bin/env bash
# L2: kopiuje kod API na maszynę wirtualną i restartuje usługę.
# Użycie: bash infra/deploy-to-vm.sh <adres-ip-lub-fqdn>
set -euo pipefail

HOST="${1:?Podaj adres maszyny, np. bash infra/deploy-to-vm.sh 20.1.2.3}"
TARGET="azureuser@${HOST}"

echo "Czekam, aż cloud-init skończy konfigurację maszyny..."
ssh -o StrictHostKeyChecking=accept-new "$TARGET" "cloud-init status --wait > /dev/null"

echo "Buduję JAR (Maven)..."
mvn -f api/pom.xml -DskipTests package

echo "Kopiuję JAR..."
ssh "$TARGET" "mkdir -p /opt/app/api"
scp api/target/upd-api.jar "${TARGET}:/opt/app/api/upd-api.jar"

echo "Restartuję usługę..."
ssh "$TARGET" "sudo systemctl restart upd-api"

sleep 2
echo
curl -fsS "http://${HOST}/health" && echo
echo "API działa pod adresem http://${HOST}/"
