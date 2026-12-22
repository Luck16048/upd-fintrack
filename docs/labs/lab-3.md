# Raport - laboratorium 3

**Zespół:** NN · **Data:** 2026-12-22 · **Tag:** `lab-3`

## Co zostało zrobione

- Dodano pliki Docker: `api/Dockerfile`, `web/Dockerfile`, `compose.yaml`.
- Backend jest w Javie, więc `api/Dockerfile` zbudowany jest pod Maven i JRE 21, a nie pod Node.js.
- `docker compose up --build` uruchamia kontenery `web` i `api`.
- Konfiguracja pochodzi ze zmiennych środowiskowych: `PORT`, `APP_VERSION`, `STORE`, `API_URL`.
- Proces API w kontenerze działa jako użytkownik `app`, nie jako root.

## Kto co zrobił

| Osoba | Zadania |
| --- | --- |
| Kmuupl | Frontend, docker compose, README |
| Luck16048 | Obraz backendu, testy części B |

## Ścieżka

- [ ] Azure
- [x] Plan B - Docker nie wymaga Azure. Laboratorium wykonane lokalnie.

## Problemy i jak je rozwiązaliśmy

- Startowy `api/Dockerfile` był pod Node.js, a projekt ma backend Java. Przepisaliśmy Dockerfile na dwa etapy: Maven buduje `upd-api.jar`, a obraz uruchomieniowy zawiera tylko JRE.
- Kontener `web` kończył się kodem 127: `/docker-entrypoint.d/40-app-config.sh: not found`. Plik miał końce linii CRLF. Zapisaliśmy go z LF i zbudowaliśmy obraz ponownie.
- W PowerShell nie działa `time` ani `curl`. Czas mierzyliśmy przez `Measure-Command`, a `/health` sprawdzaliśmy przez `curl.exe`.

## Użycie narzędzi AI

Tak. Do dopasowania Dockerfile do Javy, wyjaśnienia błędów Dockera i złożenia raportu z wyników poleceń.

## Dowody działania

### B1. Instrukcje Dockerfile

- `FROM maven:3.9-eclipse-temurin-21 AS build` — pierwszy etap: Maven i JDK 21 potrzebne do zbudowania pliku JAR.
- `WORKDIR /app` — katalog roboczy wewnątrz obrazu.
- `COPY pom.xml ./` i `COPY src ./src` — do obrazu kopiowane są opis projektu oraz pliki źródłowe.
- `RUN mvn -DskipTests package` — Maven pobiera zależności i buduje plik `upd-api.jar`.
- `FROM eclipse-temurin:21-jre-alpine` — drugi etap: tylko środowisko uruchomieniowe Java, bez Mavena.
- `ENV PORT=8080` — domyślny port API.
- `RUN apk add ... adduser` — instaluje `wget` do sprawdzania stanu kontenera i tworzy użytkownika `app`.
- `COPY --from=build` — do końcowego obrazu kopiowany jest wyłącznie gotowy plik JAR.
- `USER app` — proces uruchamiany jest jako użytkownik `app`, a nie root.
- `EXPOSE 8080` — deklaruje port kontenera.
- `HEALTHCHECK` — Docker okresowo sprawdza endpoint `/health`.
- `CMD ["java", "-jar", "upd-api.jar"]` — polecenie uruchamiające kontener.

### B3. Cache

Ponowne budowanie bez zmian trwało 3,48 s. Kroki były `CACHED`, bo żadna warstwa się nie zmieniła.

Po dopisaniu komentarza w `api/src/App.java` budowanie trwało 194,37 s. `COPY pom.xml` zostało `CACHED`. `COPY src ./src` i `RUN mvn -DskipTests package` wykonały się od nowa, bo zmienił się plik źródłowy. Samo `mvn package` zajęło 186,3 s.

### B4 i B5. Rozmiary obrazów

| Obraz | Disk usage | Content size |
| --- | --- | --- |
| `upd-api:dev` | 440 MB | 146 MB |
| `upd-api:naiwny` | 1,17 GB | 408 MB |

Obraz naiwny jest większy, bo zostaje w nim pełny obraz z JDK i Mavenem. Obraz `dev` jest dwuetapowy: do uruchomienia trafia tylko JRE alpine i gotowy plik JAR.

### B6. Zmienna środowiskowa

Kontener uruchomiono z `APP_VERSION=kontener`. `/health` zwrócił `"version":"kontener"`.

### B7. whoami

```text
upd-api:dev    -> app
upd-api:naiwny -> root
Root w kontenerze jest ryzykiem, bo proces z uprawnieniami administratora przy błędzie lub włamaniu może zmieniać pliki obrazu i działać poza samym API.
C4. Restart i dane
Po zatrzymaniu compose i ponownym docker compose up lista wpisów była pusta. Backend trzyma dane w pamięci procesu (STORE=memory). Przy restarcie kontener api powstaje od nowa, więc dane z poprzedniego uruchomienia znikają. Ten problem rozwiążemy na L6.
C5. Logi API
{"level":"info","method":"GET","path":"/api/transactions","status":200,"ms":47}
{"level":"info","method":"POST","path":"/api/transactions","status":201,"ms":91}
{"level":"info","method":"GET","path":"/api/transactions","status":200,"ms":1}
api/.dockerignore
test i target/ nie są potrzebne w gotowym obrazie. .env* nie powinien trafić do obrazu, bo może zawierać sekrety.