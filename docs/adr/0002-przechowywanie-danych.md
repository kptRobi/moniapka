# ADR-0002: Przechowywanie danych
**Status:** Zaakceptowana (dla prototypu)

## Kontekst
Plan zawiera dane wrażliwe (leki, wizyty). Nie chcemy własnego serwera ani kont.

## Decyzja
Jeden dokument na element (nie jedna wielka lista), zapis lokalny w `localStorage` jako cache oraz kopia w prywatnej przestrzeni użytkownika magazynu artefaktu (`data/users/<id>/`, niewidoczna nawet dla właściciela strony). Ręczna kopia zapasowa przez schowek.

## Konsekwencje
+ Brak serwera do utrzymania, dane przy użytkowniku. Jeden dokument na element ogranicza nadpisywanie zmian z dwóch urządzeń.
− Działa tylko po zalogowaniu w aplikacji Claude; poza nią plan jest tylko w jednej przeglądarce.
− Zależność od platformy (R3).

## Alternatywy
Własny backend (koszt, RODO, utrzymanie); Google Drive/Sheets (dodatkowe uprawnienia); Room na telefonie (po przejściu na natywną apkę, patrz ADR-0001).
