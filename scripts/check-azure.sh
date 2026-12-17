#!/usr/bin/env bash
# Test uprawnień konta Azure dla przedmiotu UPD.
# Tworzy kilka darmowych zasobów w tymczasowej grupie zasobów, zapisuje wynik
# do pliku Markdown i na końcu usuwa grupę zasobów.
#
# Użycie: bash scripts/check-azure.sh [region]   (domyślnie: polandcentral)

set -u

LOCATION="${1:-polandcentral}"
SUFFIX="$(date +%s | tail -c 7)$RANDOM"
RG="upd-check-${SUFFIX}"
STORAGE="updchk${SUFFIX}"
STORAGE="${STORAGE:0:24}"
PLAN="upd-plan-${SUFFIX}"
SWA="upd-swa-${SUFFIX}"
LOGIN="$(git config user.name 2>/dev/null | tr ' ' '-' | tr '[:upper:]' '[:lower:]')"
LOGIN="${LOGIN:-student}"
REPORT="azure-check-${LOGIN}.md"

if ! command -v az >/dev/null 2>&1; then
  echo "Brak Azure CLI. Zainstaluj je albo użyj Codespaces." >&2
  exit 1
fi

if ! az account show >/dev/null 2>&1; then
  echo "Nie jesteś zalogowana/zalogowany. Uruchom: az login --use-device-code" >&2
  exit 1
fi

SUB_NAME="$(az account show --query name -o tsv)"
SUB_ID="$(az account show --query id -o tsv)"
TENANT="$(az account show --query tenantId -o tsv)"

{
  echo "## Test konta Azure - ${LOGIN}"
  echo
  echo "- Data: $(date '+%Y-%m-%d %H:%M')"
  echo "- Subskrypcja: ${SUB_NAME}"
  echo "- Identyfikator subskrypcji: ...${SUB_ID: -6}"
  echo "- Tenant: ...${TENANT: -6}"
  echo "- Region testu: ${LOCATION}"
  echo
  echo "| Test | Wynik | Szczegóły |"
  echo "| --- | --- | --- |"
} > "$REPORT"

# run "nazwa testu" komenda...
run() {
  local name="$1"; shift
  echo "-> ${name}..."
  local out
  if out="$("$@" 2>&1)"; then
    echo "| ${name} | OK | |" >> "$REPORT"
    return 0
  else
    local msg
    msg="$(echo "$out" | grep -iE 'error|code|message|not allowed|forbidden|disallowed' | head -n 1 | tr '|' '/' | cut -c1-180)"
    echo "| ${name} | BŁĄD | ${msg:-zobacz terminal} |" >> "$REPORT"
    return 1
  fi
}

RG_OK=0
run "Utworzenie grupy zasobów (${LOCATION})" \
  az group create --name "$RG" --location "$LOCATION" --output none && RG_OK=1

if [ "$RG_OK" -eq 1 ]; then
  run "Konto magazynu (Storage Account, Standard_LRS)" \
    az storage account create --name "$STORAGE" --resource-group "$RG" \
      --location "$LOCATION" --sku Standard_LRS --kind StorageV2 \
      --allow-blob-public-access false --output none

  run "Plan App Service F1 (Linux)" \
    az appservice plan create --name "$PLAN" --resource-group "$RG" \
      --location "$LOCATION" --sku F1 --is-linux --output none

  # Static Web Apps jest dostępne tylko w wybranych regionach - używamy westeurope.
  run "Static Web App (Free, westeurope)" \
    az staticwebapp create --name "$SWA" --resource-group "$RG" \
      --location westeurope --sku Free --output none
else
  echo "| Pozostałe testy zasobów | POMINIĘTE | brak grupy zasobów - spróbuj innego regionu |" >> "$REPORT"
fi

# Dostawcy zasobów potrzebni w semestrze
for ns in Microsoft.Web Microsoft.Storage Microsoft.App Microsoft.ContainerRegistry Microsoft.Compute Microsoft.Insights; do
  state="$(az provider show --namespace "$ns" --query registrationState -o tsv 2>/dev/null || echo 'brak dostępu')"
  echo "| Dostawca ${ns} | ${state} | |" >> "$REPORT"
done

# Rejestracja aplikacji w Entra ID - na kontach uczelnianych zwykle zablokowana
APP_ID=""
if APP_ID="$(az ad app create --display-name "upd-check-${SUFFIX}" --query appId -o tsv 2>/dev/null)" && [ -n "$APP_ID" ]; then
  echo "| Rejestracja aplikacji w Entra ID | OK | |" >> "$REPORT"
  az ad app delete --id "$APP_ID" >/dev/null 2>&1
else
  echo "| Rejestracja aplikacji w Entra ID | BŁĄD | spodziewane na kontach uczelnianych |" >> "$REPORT"
fi

# Sprzątanie
if [ "$RG_OK" -eq 1 ]; then
  echo "-> Usuwanie grupy zasobów ${RG} (w tle)..."
  az group delete --name "$RG" --yes --no-wait
  echo >> "$REPORT"
  echo "Grupa zasobów ${RG} została zlecona do usunięcia." >> "$REPORT"
fi

echo
echo "Gotowe. Wynik zapisany w pliku: ${REPORT}"
echo "Wklej jego zawartość do Issue 'Test konta Azure'. Nie commituj tego pliku."
echo
cat "$REPORT"
