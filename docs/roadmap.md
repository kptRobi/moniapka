# Roadmapa i backlog

Kamień milowy (M) to punkt, w którym coś konkretnego działa i można to sprawdzić. Kryteria ukończenia (DoD, „definition of done”) mówią, kiedy zadanie naprawdę jest skończone.

```mermaid
flowchart LR
  M0[M0 Fundament] --> M1[M1 Prototyp sprawdzony]
  M1 --> M2[M2 Silnik w testach]
  M2 --> M3[M3 MVP na Androida]
  M3 --> M4[M4 Leki i kalendarz]
  M4 --> M5[M5 Beta i publikacja]
```

## Kamienie milowe
| M | Cel | Kryterium zaliczenia |
|---|---|---|
| M0 | Fundament | Repo z dokumentacją, podjęta decyzja [ADR-0001](adr/0001-platforma.md), szkielet CI pomijający zmiany w samych dokumentach |
| M1 | Prototyp webowy sprawdzony | Prototyp uruchomiony bez błędów; użytkownik przeszedł jeden realny tydzień i spisał uwagi |
| M2 | Silnik planowania w testach | Silnik wydzielony z widoków; testy jednostkowe, pokrycie silnika ≥ 70% z progiem w CI |
| M3 | MVP na Androida | Kotlin + Compose: sztywne wydarzenia, cele, obowiązki, widoki Dziś/Tydzień, dane w Room; testy UI na emulatorze w CI |
| M4 | Leki, kalendarz i warstwa LLM | Niezawodne przypomnienia o lekach (zadania alarmowe), import Kalendarza Google, pokrycie ≥ 80% |
| M5 | Beta i publikacja | Zamknięta beta (dla nowego konta osobistego: min. 12 testerów przez 14 dni), zamknięte działania z [`docs/legal/action-list.md`](legal/action-list.md), wpis w Google Play |

## Backlog (kolejność = priorytet)
| ID | Zadanie | Kamień | Kryteria ukończenia |
|---|---|---|---|
| B1 | Uruchomić i naprawić prototyp web | M1 | Wszystkie widoki otwierają się bez błędów w konsoli; ręczny scenariusz z listy funkcji przechodzi |
| B2 | Decyzja web vs natywny | M0 | ADR-0001 „Zaakceptowana”: natywny Android (zrobione) |
| B15 | Ekrany onboardingu klucza i zgody (instrukcja w aplikacji) | M4 | Użytkownik bez wiedzy technicznej przechodzi od zera do działającego klucza w ≤ 5 minut (test z realną osobą) |
| B16 | Automatyczny wybór ścieżki: Gemini → Nano → solver | M4 | Testy: brak klucza, brak sieci, limit, błąd 5xx; za każdym razem powstaje poprawny plan |
| B13 | Warstwa LLM BYOK z anonimizacją | M4 | Zgoda użytkownika, klucz w Keystore, w żądaniu brak nazw leków; plan z LLM przechodzi walidację silnika |
| B14 | Zapis planu do osobnego kalendarza Google | M4 | Kalendarz „Planer” tworzy się i czyści; konflikty rozwiązane testem |
| B3 | Wydzielić silnik planowania | M2 | Czyste funkcje bez DOM; ≥ 15 testów, w tym dzień ciasny, dzień pusty, brak miejsca |
| B4 | CI: testy + próg pokrycia + `paths-ignore` | M2 | PR ze zmianą tylko w `docs/` nie uruchamia CI; spadek pokrycia poniżej progu blokuje scalenie |
| B5 | Szkielet projektu Android | M3 | Aplikacja startuje na emulatorze, CI buduje APK |
| B6 | Model danych w Room + migracje | M3 | Test migracji; dane przeżywają restart |
| B7 | Widoki Dziś i Tydzień | M3 | Odhaczanie zapisuje się; test UI przechodzi na emulatorze |
| B8 | Kreator „Zaplanuj tydzień” | M3 | Wskazanie dni gotowania/zakupów zmienia plan; test jednostkowy i UI |
| B9 | Przypomnienia o lekach | M4 | Alarm działa po restarcie telefonu i w trybie oszczędzania baterii (test ręczny na 2 urządzeniach) |
| B10 | Import Kalendarza Google (tylko odczyt) | M4 | Wydarzenia tygodnia stają się sztywnymi elementami; obsługa braku uprawnień i braku sieci |
| B11 | Kopia zapasowa i eksport | M4 | Eksport i import pliku daje identyczny plan |
| B12 | Przegląd prawny i wpis w Google Play | M5 | Wszystkie punkty P1 z [`docs/legal/action-list.md`](legal/action-list.md) zamknięte, formularz Data safety i deklaracje Play wypełnione, polityka prywatności pod adresem URL |
