#!/usr/bin/env bash
# L2: kopiuje kod API na maszynę wirtualną i restartuje usługę.
# Użycie: bash infra/deploy-to-vm.sh <adres-ip-lub-fqdn>
set -euo pipefail

HOST="${1:?Podaj adres maszyny, np. bash infra/deploy-to-vm.sh 20.1.2.3}"
TARGET="azureuser@${HOST}"

echo "Czekam, aż cloud-init skończy konfigurację maszyny..."
ssh -o StrictHostKeyChecking=accept-new "$TARGET" "cloud-init status --wait > /dev/null"

echo "Kopiuję kod API..."
ssh "$TARGET" "mkdir -p /opt/app/api"
scp -r api/package.json api/package-lock.json api/src "${TARGET}:/opt/app/api/"

echo "Instaluję zależności i restartuję usługę..."
ssh "$TARGET" "cd /opt/app/api && npm ci --omit=dev && sudo systemctl restart upd-api"

sleep 2
echo
curl -fsS "http://${HOST}/health" && echo
echo "API działa pod adresem http://${HOST}/"
