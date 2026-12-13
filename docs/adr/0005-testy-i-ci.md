# ADR-0005: Strategia testów i CI
**Status:** Proponowana

## Kontekst
Wymaganie: dobre pokrycie testami, raport z progiem w CI, testy jednostkowe i testy UI na emulatorze w GitHub Actions, CI pomija zmiany w samych dokumentach. Dziś nie ma żadnych testów.

## Decyzja
- Silnik planowania wydzielić z widoków i pokryć testami jednostkowymi (to tu jest ryzyko).
- Etap webowy: testy jednostkowe (Vitest) + testy UI w przeglądarce (Playwright), próg pokrycia w CI.
- Etap natywny: testy jednostkowe JUnit + Kover (raport pokrycia z progiem), testy UI Compose na emulatorze (workflow z `reactivecircus/android-emulator-runner`).
- Workflow z `paths-ignore: ['docs/**', '**.md']`, żeby zmiany samych dokumentów nie uruchamiały CI.
- Startowy próg pokrycia 70% silnika, rosnący do 80%.

## Konsekwencje
+ Błędy planowania wychodzą przed użytkownikiem. − Wymaga repozytorium i czasu na konfigurację; emulator w CI jest wolny (kilka–kilkanaście minut).

## Alternatywy
Tylko testy ręczne (tanie, ale kruche); próg 100% (zachęca do pustych testów).
