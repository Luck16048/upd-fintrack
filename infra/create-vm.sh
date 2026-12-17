#!/usr/bin/env bash
# L2, wariant 1: maszyna wirtualna przez Azure CLI (podejście imperatywne).
# Użycie: bash infra/create-vm.sh [region] [rozmiar]
set -euo pipefail

LOCATION="${1:-polandcentral}"
SIZE="${2:-Standard_B1s}"
RG="${RG:-upd-lab2-rg}"
VM="${VM:-upd-vm}"

echo "Tworzę grupę zasobów ${RG} w regionie ${LOCATION}..."
az group create --name "$RG" --location "$LOCATION" --output none

echo "Tworzę maszynę ${VM} (${SIZE}). To potrwa 2-3 minuty..."
az vm create \
  --resource-group "$RG" \
  --name "$VM" \
  --image Ubuntu2404 \
  --size "$SIZE" \
  --admin-username azureuser \
  --generate-ssh-keys \
  --custom-data infra/cloud-init.yaml \
  --public-ip-sku Standard \
  --output none

echo "Otwieram port 80 (HTTP)..."
az vm open-port --resource-group "$RG" --name "$VM" --port 80 --priority 1010 --output none

IP="$(az vm show -d --resource-group "$RG" --name "$VM" --query publicIps -o tsv)"
echo
echo "Gotowe. Adres IP: ${IP}"
echo "Logowanie:      ssh azureuser@${IP}"
echo "Postęp cloud-init na maszynie: cloud-init status --wait"
echo "Wdrożenie API:  bash infra/deploy-to-vm.sh ${IP}"
echo
echo "PAMIĘTAJ po zajęciach: az group delete --name ${RG} --yes --no-wait"
