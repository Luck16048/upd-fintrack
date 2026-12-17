#!/usr/bin/env bash
# Sprawdza, czy w środowisku są narzędzia potrzebne na laboratoriach UPD.
# Użycie: bash scripts/check-env.sh

missing=0

check() {
  local name="$1" cmd="$2" needed_from="$3"
  local out
  if out="$(eval "$cmd" 2>/dev/null | head -n 1)" && [ -n "$out" ]; then
    printf "  OK      %-26s %s\n" "$name" "$out"
  else
    printf "  BRAK    %-26s (potrzebne od %s)\n" "$name" "$needed_from"
    missing=$((missing + 1))
  fi
}

echo "Narzędzia wymagane na laboratoriach:"
check "git"                   "git --version"                 "L1"
check "node"                  "node --version"                "L1"
check "npm"                   "npm --version"                 "L1"
check "python3"               "python3 --version"             "L1"
check "az (Azure CLI)"        "az version --query '\"azure-cli\"' -o tsv" "L1"
check "firebase (CLI)"        "firebase --version"            "L1"
check "docker"                "docker --version"              "L3"
check "docker compose"        "docker compose version"        "L3"
check "java (API)"             "java -version 2>&1 | grep -i version"            "API"
check "mvn (API)"              "mvn -version"                                    "API"
check "func (Functions Core)" "func --version"                "L7"
check "gh (GitHub CLI)"       "gh --version"                  "opcjonalne"

echo
if [ "$missing" -eq 0 ]; then
  echo "Wszystko gotowe."
else
  echo "Brakuje narzędzi: ${missing}. Zainstaluj je według docs/labs/lab-1.md (część B)."
  echo "Narzędzia potrzebne od L3 i później można doinstalować przed tymi zajęciami."
fi
