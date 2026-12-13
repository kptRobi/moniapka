# ADR-0004: Integracja z Kalendarzem Google
**Status:** Proponowana (czeka na zgodę użytkownika na zakres i sposób)

## Kontekst
Użytkownik chce raz w tygodniu wrzucić kalendarz, żeby planer znał sztywne rzeczy; kalendarz może być „źle podpięty”, więc potrzebny jest też ręczny tryb.

## Decyzja (rekomendacja)
Import jednokierunkowy, tylko odczyt, na żądanie (przycisk w widoku „Zaplanuj tydzień”), przez konektor Kalendarza w aplikacji Claude. Kategoria zgadywana po słowach w tytule, do poprawienia ręcznie. Nic nie jest zapisywane z powrotem do kalendarza.

## Konsekwencje
+ Minimalne uprawnienia, brak własnej autoryzacji OAuth.
− Działa tylko w aplikacji Claude. Format odpowiedzi konektora zgadliśmy z przykładu i trzeba go zweryfikować (R4).
− Wydarzenia całodniowe i wielodniowe są pomijane.

## Alternatywy
Własne OAuth do Google Calendar API (po wersji natywnej); import pliku .ics (działa wszędzie, ale ręcznie); zapis planu do kalendarza (osobna decyzja, wymaga zgody i uprawnień zapisu).
