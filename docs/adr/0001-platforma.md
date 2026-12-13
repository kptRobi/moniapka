# ADR-0001: Platforma (web vs natywny Android)
**Status:** Zaakceptowana (decyzja użytkownika, 2026-12-13)

## Kontekst
Użytkownik chce aplikację na Androida, którą instaluje się ze sklepu Play. Najważniejsze wymagania: niezawodne przypomnienia o lekach, działanie bez internetu i wygodna obsługa. Prototyp webowy (jeden plik HTML) nie był jeszcze uruchomiony ani testowany.

## Decyzja
Budujemy **natywną aplikację na Androida: Kotlin + Jetpack Compose**, dane w bazie Room (lokalna baza SQLite na telefonie), przypomnienia przez systemowe alarmy (AlarmManager). Prototyp webowy zostaje jako **makieta**: służy do sprawdzenia układu ekranów i logiki, nie jest rozwijany dalej.

## Wyjaśnienie: czym jest PWA
PWA (Progressive Web App) to zwykła strona internetowa, którą można „zainstalować” na ekranie głównym telefonu, żeby wyglądała jak aplikacja. Ten sam kod działa w przeglądarce po zalogowaniu na stronie, więc analogia ze Spotify jest dobra, z tą różnicą, że w PWA aplikacja i strona są jednym i tym samym programem. Ograniczenia: system usypia strony działające w tle, więc przypomnienie może się nie odezwać, a praca offline i dostęp do funkcji telefonu są słabsze niż w aplikacji ze sklepu.

## Konsekwencje
+ Niezawodne alarmy o lekach (także po restarcie telefonu), praca offline, wygoda użycia, dostęp do sklepu Play.
− Dłuższy start: repozytorium, projekt Android, emulator w CI. Silnik planowania z prototypu trzeba przepisać na Kotlin (testy jednostkowe ułatwią przeniesienie).
− Trzeba przejść wymagania Google Play (patrz przegląd prawny).

## Alternatywy
1. Tylko web/PWA: najtaniej, ale bez gwarantowanych przypomnień (odrzucona).
2. Cross-platform (Flutter/React Native): zbędne, skoro celem jest tylko Android.
