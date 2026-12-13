# ADR-0001: Platforma (web vs natywny Android)
**Status:** Proponowana (czeka na decyzję użytkownika)

## Kontekst
Użytkownik chce aplikację na Androida. Najbardziej potrzebne funkcje (plan, przypomnienia o lekach) wymagają niezawodnych powiadomień.

## Decyzja (rekomendacja)
Najpierw wersja webowa (szybka, do sprawdzenia, czy logika planowania pasuje do życia), potem natywna Kotlin + Jetpack Compose, gdy logika się sprawdzi.

## Konsekwencje
+ Efekt widoczny od razu, tanie poprawki.
− Web nie zapewni niezawodnych powiadomień o lekach (patrz ryzyko R1).
− Silnik planowania trzeba będzie przepisać na Kotlin (zaplanuj testy, które przeniosą się 1:1).

## Alternatywy
1. Tylko web/PWA: najtaniej, ale bez gwarantowanych przypomnień.
2. Od razu natywna: najlepsze przypomnienia, ale potrzebne repo, emulator, dłuższy start.
3. Cross-platform (Flutter/React Native): zbędne, skoro celem jest tylko Android.
