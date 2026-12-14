# ADR-0003: Algorytm planowania
**Status:** Proponowana (kierunek wskazany przez użytkownika: LLM jako główna ścieżka). Przegląd prawny wykonany 2026-12-13 ([legal/](../legal/README.md)): kierunek możliwy **pod warunkami** z sekcji „Warunki z przeglądu prawnego” poniżej. Do akceptacji czeka jeszcze próba na realnym tygodniu i konsultacja punktu 1 z tej sekcji.

## Kontekst
Użytkownik chce, by plan sam optymalizował czas: w dzień z 3 godzinami wolnego pasuje trening, we wtorek z pół godziną lepiej 15 minut włoskiego. Ten algorytm jest sercem aplikacji. Użytkownik skłania się ku wykorzystaniu modelu językowego (LLM), a obawia się RODO. Dane o lekach i wizytach to **dane dotyczące zdrowia**, czyli szczególna kategoria danych (art. 9 RODO), z podwyższonymi wymaganiami.

## Warianty
**A. Klasyczna heurystyka (solver)** – zwykły algorytm: sztywne wydarzenia, potem obowiązki cykliczne, potem cele rozmieszczane w dniach z największym wolnym czasem, z unikaniem dni pod rząd i skracaniem sesji (z 45 min do 15 min) gdy dzień jest ciasny. Zalety: działa offline, przewidywalny, darmowy, łatwy do testów, zero kwestii RODO. Wady: sztywniejszy, nie „rozumie” niuansów typu „po pracy nie mam siły na trening”.

**B. LLM jako jedyny planista** – model dostaje opis tygodnia i zwraca plan. Zalety: elastyczność i naturalny język. Wady: wymaga internetu, odpowiedzi bywają błędne (nakładające się terminy) i trzeba je walidować, koszt, wysyłanie danych na zewnątrz.

**C. Hybryda (wybrana)** – LLM jest główną ścieżką, ale każdy plan przechodzi walidację silnika, a heurystyka A jest siatką bezpieczeństwa. Bez klucza i bez internetu aplikacja nadal działa w pełni.

## Decyzja (kierunek użytkownika, 2026-12-13)
Trzy ścieżki planowania, używane w tej kolejności, z **automatycznym przejściem do następnej** przy braku klucza, braku internetu, błędzie lub limicie zapytań:

1. **Główna: LLM z własnym kluczem Gemini (BYOK, „bring your own key”).** Zapytania idą prosto z telefonu do Google, bez naszego serwera, więc nie prowadzimy własnego solvera ani nie pośredniczymy w przetwarzaniu danych.
2. **Awaryjna: Gemini Nano na telefonie.** To mały model działający lokalnie (przez systemowy AICore / ML Kit GenAI), bez internetu i bez wysyłania danych. Ograniczenie: dostępny tylko na wybranych, nowszych telefonach, więc nie można go zakładać u każdego. Jakość niższa niż modelu w chmurze.
3. **Ostateczna: klasyczny solver** (heurystyka, wariant A). Zawsze dostępny offline. Pełni też drugą rolę: **waliduje** wynik z LLM (brak nakładek, tylko wolne okna, sztywne wydarzenia nietknięte) i poprawia go lub odrzuca.

### Kroki dla użytkownika (onboarding klucza)
1. Aplikacja wyjaśnia prostym językiem, po co klucz i co zostanie wysłane (patrz [instrukcja](../user-guide-llm.md)).
2. Użytkownik zakłada klucz w Google AI Studio (konto Google wystarcza).
3. Kopiuje klucz i wkleja do aplikacji ze schowka (przycisk „Wklej”). Aplikacja czyści schowek po wklejeniu, o ile system na to pozwala.
4. Klucz jest zapisywany w **Android Keystore** (szyfrowany magazyn systemu), nigdy w zwykłych plikach ani w kopii zapasowej.
5. Aplikacja pokazuje ekran **jawnej zgody** z listą tego, co jest wysyłane, i dopiero po jej zatwierdzeniu włącza ścieżkę 1. Zgodę można wycofać w ustawieniach, co usuwa klucz.
6. Brak klucza, brak zgody, limit lub błąd: cicho przechodzimy do ścieżki 2, a potem 3 i pokazujemy użytkownikowi, której ścieżki użyto.

Podpięcie konta Google przez OAuth zamiast klucza jest możliwe, ale trudniejsze (weryfikacja aplikacji przez Google), więc na start klucz API.

## RODO i prywatność
- Do LLM wysyłamy wyłącznie **zanonimizowane dane**: wolne sloty (np. „pn 17:00–20:00”) i cele („cel A, 3×, 20–45 min”), **bez nazw leków, specjalistów i wizyt**. Nazwy pozostają na telefonie i są podstawiane z powrotem po otrzymaniu odpowiedzi.
- Warstwa LLM jest **domyślnie wyłączona** i włącza się po jawnej zgodzie z opisem, co jest wysyłane.
- Uwaga: darmowy poziom (free tier) Gemini API może pozwalać Google na użycie danych do ulepszania usług. Użytkownik musi o tym wiedzieć, a w tekście dla użytkownika zachowujemy spokojny ton: ścieżka domyślna jest darmowa, płatny model to wzmianka dla zaawansowanych (decyzja użytkownika, 2026-12-14).
- Anonimizacja przed zapisem lokalnym nie jest potrzebna, bo dane zostają na telefonie; anonimizujemy dopiero na wyjściu, przed wysłaniem. Ścieżka Gemini Nano nie wysyła nic poza telefon, więc może dostać pełniejsze dane (do potwierdzenia w przeglądzie prawnym).

## Warunki z przeglądu prawnego (2026-12-13)
1. **Regulamin Gemini API** ([szczegóły](../legal/data-sources-and-apis.md)): tylko 18+; zakaz porad medycznych; w UE/EOG/UK/Szwajcarii dla klientów API udostępnianych użytkownikom dozwolone są wyłącznie usługi płatne. Domyślna ścieżka dla użytkownika pozostaje darmowa, bez zachęty do płatnego rozliczenia (decyzja użytkownika, 2026-12-14); dla użytku własnego i znajomych to nie blokuje. Zgodność darmowego klucza BYOK z regulaminem w UE przed publiczną publikacją: **[DO KONSULTACJI]**, szczegóły w dokumentach prawnych.
2. **LLM nie dotyka leków i suplementów.** Godziny przyjmowania ustala użytkownik i silnik, nigdy model. Wysyłamy tylko wolne sloty i cele (zanonimizowane), bez nazw leków, wizyt i tytułów; automatyczny test sprawdza ładunek.
3. **Zgoda wyraźna** (art. 9 ust. 2 lit. a RODO), osobna, wycofywalna; warstwa domyślnie wyłączona; potwierdzenie wieku 18+.
4. **Gemini Nano** dostaje tę samą zanonimizowaną postać (spójna zgoda), a przed wydaniem sprawdzamy, czy użyte API nie jest w wersji „preview” (regulamin ML Kit GenAI zabrania takich funkcji w produkcji).
5. Oznaczenie w UI „plan zaproponowany przez AI”.

## Konsekwencje
+ Aplikacja zawsze działa dzięki ścieżkom 2 i 3. Brak naszego serwera i kosztów. Odpowiedzialność za konto i klucz jest po stronie użytkownika.
− Użytkownik musi sam założyć klucz (próg wejścia, patrz R16). Plan zależy od limitów darmowego poziomu Gemini i od zmian w ich zasadach. Trzy ścieżki to więcej kodu i testów, każda z innym stylem wyników. Jakość planu z LLM trudna do zagwarantowania, stąd walidacja.
− Jeśli „serce aplikacji” ma się opierać na LLM, ryzyko jakości (R5) rośnie. Użytkownik zaakceptował ten kompromis.

## Odrzucone na start
Hostowany przez nas darmowy, kolejkowany LLM: koszt, utrzymanie, a przede wszystkim robi z nas **procesora danych** zdrowotnych (obowiązki umowne, rejestr przetwarzania, ewentualna ocena skutków). Do rozważenia dopiero po przeglądzie prawnym. Solver z ograniczeniami (np. OR-Tools): lepsze optimum, ale ciężki w aplikacji mobilnej.
