# ADR-0003: Algorytm planowania
**Status:** Zaakceptowana (do walidacji na realnym tygodniu)

## Kontekst
Użytkownik chce, by plan sam optymalizował czas: w dzień z 3 godzinami wolnego pasuje trening, we wtorek z pół godziną lepiej 15 minut włoskiego.

## Decyzja
Prosta heurystyka zachłanna (bez sztucznej inteligencji), krok po kroku:
1. Sztywne wydarzenia i przerwy między nimi.
2. Obowiązki cykliczne (zakupy co 2–4 dni itd.), z możliwością ręcznego wskazania dni na dany tydzień.
3. Cele tygodniowe: dla każdego powtórzenia wybierz dzień z największą ilością wolnego czasu, w którym pełna sesja się mieści; unikaj dni pod rząd; gdy brak miejsca, skróć sesję do ustawionego minimum.
4. Co się nie zmieściło, jest wypisane jawnie.

## Konsekwencje
+ Przewidywalne, wytłumaczalne, bez zależności zewnętrznych, łatwe do testów jednostkowych.
− Nie znajduje optimum globalnego; kolejność celów (sport, zdrowie, rozwój, hobby, przyjemności) wpływa na wynik.

## Alternatywy
Programowanie z ograniczeniami (solver): lepsze optimum, ale ciężkie i trudne do wytłumaczenia; sugestie od modelu AI: nieprzewidywalne, wymagają sieci i podnoszą kwestie prywatności.
