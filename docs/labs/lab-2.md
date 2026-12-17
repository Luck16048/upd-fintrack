# Raport - laboratorium 2

Zespół: NN · Data: 2026-12-17 · Tag: lab-2

## Co zostało zrobione

- API i formularz używają zasobu transactions (title, amount, category, date). Reguła: amount > 0.
- API działa na maszynie wirtualnej. Adres /health zwraca status: ok, version: vm.
- Nginx na porcie 80 przekazuje ruch do API na 127.0.0.1:8080.
- Część E opisana według planu B (Azure niedostępny). W infra/main.bicep nazwa maszyny to upd-fintrack. Szablon nie był wdrażany drugi raz.

## Kto co zrobił

| Osoba | Zadania (Issues / PR) |
| --- |---------------------|
| Kmuupl | Frontend, maszyna AWS |
| Luck16048 | Backend API | raport |

## Ścieżka

- [ ] Azure
- [x] Plan B - dlaczego: konto Azure for Students nie działa (raport lab-1). Maszyna jest w AWS EC2, region eu-north-1.

## Problemy i jak je rozwiązaliśmy

- Azure niedostępny → EC2 fintrack-app-server zamiast az i Bicep.
- Na Ubuntu użytkownik to ubuntu, nie azureuser → usługa systemd uruchomiona jako ubuntu.
- upd-api.jar zebrany lokalnie (mvn package) i skopiowany przez scp do /opt/app/api/.

## Użycie narzędzi AI

Tak. Do wyjaśnienia instrukcji, dopasowania pól formularza do API i poleceń na maszynie (nginx, scp, systemd).

## Dowody działania

### /health

![health](health.png)

### D4 — usługa, logi, nginx

![maszyna](maszyna.png)

![ec2](ec2.png)

### Zasoby (odpowiednik D5)

| Zasób | Typ |
| --- | --- |
| fintrack-app-server (i-0e9ee680a5753a54e) | EC2 |
| 13.53.64.37 | publiczny adres IP |
| vpc-0dc3a9c73099e90e1 | VPC |
| subnet-0dcd7d75d04b4b5115 | podsieć |
| vol-01a424df13755ec9b | dysk EBS |
| fintrack-ec2-key | klucz SSH |

### D a E

Część D jest imperatywna: kolejne polecenia na żywej maszynie (apt, nginx, scp, systemd). Część E jest deklaratywna: infra/main.bicep opisuje docelowy stan. Przy drugim wdrożeniu tego samego szablonu (E7) istniejące zasoby nie są tworzone od nowa, jeśli już pasują do pliku. Ręczne kroki trzeba odtwarzać samemu i łatwo coś pominąć. Tego drugiego wdrożenia nie było, bo nie ma subskrypcji Azure.

### Sprzątanie (G1)

Grup upd-lab2-rg i upd-lab2-bicep-rg nie tworzyłam. Nie ma czego usuwać. Maszynę AWS po zrzutach można zatrzymać (Stop), nie usuwać.