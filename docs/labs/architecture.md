# Architektura aplikacji

## Diagram

```mermaid
flowchart LR
  U[Użytkownik - przeglądarka] -->|HTTP 80| N[nginx na VM]
  N -->|localhost:8080| A[API Java na VM]
  A --> M[(Dane w pamięci)]
```

## Elementy i usługi

| Element | Usługa | Model | Uzasadnienie |
| --- | --- | --- | --- |
| Frontend | pliki statyczne, lokalnie | — | Na L2 strona nie jest w chmurze. Wysyła żądania do API. |
| Backend API | maszyna wirtualna EC2 i nginx | IaaS | Własny serwer i reverse proxy. API uruchamia systemd: `java -jar` na porcie 8080. |
| Dane | pamięć procesu na tej samej VM | IaaS | `STORE=memory`. Osobnej bazy nie ma, po restarcie dane znikają. |

## Co zmieni się w kolejnych laboratoriach

W kolejnych laboratoriach API przejdzie z ręcznie skonfigurowanej maszyny do kontenerów. Dane z pamięci procesu zastąpi baza danych, a dostęp użytkowników oprze się na logowaniu.

## Szacunkowe koszty

[Na L9: ile kosztowałoby utrzymanie aplikacji poza darmowymi limitami - kalkulator Azure i cennik Firebase.]
