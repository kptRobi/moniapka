# ADR-0003: Algorytm planowania
**Status:** Proponowana (kierunek wskazany przez użytkownika: LLM; rekomendacja poniżej czeka na potwierdzenie)

## Kontekst
Użytkownik chce, by plan sam optymalizował czas: w dzień z 3 godzinami wolnego pasuje trening, we wtorek z pół godziną lepiej 15 minut włoskiego. Ten algorytm jest sercem aplikacji. Użytkownik skłania się ku wykorzystaniu modelu językowego (LLM), a obawia się RODO. Dane o lekach i wizytach to **dane dotyczące zdrowia**, czyli szczególna kategoria danych (art. 9 RODO), z podwyższonymi wymaganiami.

## Warianty
**A. Klasyczna heurystyka (solver)** – zwykły algorytm: sztywne wydarzenia, potem obowiązki cykliczne, potem cele rozmieszczane w dniach z największym wolnym czasem, z unikaniem dni pod rząd i skracaniem sesji (z 45 min do 15 min) gdy dzień jest ciasny. Zalety: działa offline, przewidywalny, darmowy, łatwy do testów, zero kwestii RODO. Wady: sztywniejszy, nie „rozumie” niuansów typu „po pracy nie mam siły na trening”.

**B. LLM jako jedyny planista** – model dostaje opis tygodnia i zwraca plan. Zalety: elastyczność i naturalny język. Wady: wymaga internetu, odpowiedzi bywają błędne (nakładające się terminy) i trzeba je walidować, koszt, wysyłanie danych na zewnątrz.

**C. Hybryda (rekomendowana)** – heurystyka A jest bazą, która zawsze działa offline i daje poprawny plan. Opcjonalna warstwa LLM poprawia lub proponuje zmiany, a jej wynik przechodzi walidację tym samym silnikiem (żadnych nakładek, nic poza wolnymi oknami). Bez LLM aplikacja działa w pełni.

## Decyzja (rekomendacja)
Wariant C. Warstwa LLM działa w modelu **BYOK** („bring your own key”): użytkownik sam wkleja własny klucz API Gemini. Klucz jest zapisany w Android Keystore (szyfrowany magazyn systemu), a zapytania idą **prosto z telefonu** do Google, bez naszego serwera. Dzięki temu nie prowadzimy własnego solvera ani nie pośredniczymy w przetwarzaniu danych. Podpięcie konta Google przez OAuth jest możliwe, ale trudniejsze i wymaga weryfikacji aplikacji przez Google, więc na start proponujemy klucz API.

## RODO i prywatność
- Do LLM wysyłamy wyłącznie **zanonimizowane dane**: wolne sloty (np. „pn 17:00–20:00”) i cele („cel A, 3×, 20–45 min”), **bez nazw leków, specjalistów i wizyt**. Nazwy pozostają na telefonie i są podstawiane z powrotem po otrzymaniu odpowiedzi.
- Warstwa LLM jest **domyślnie wyłączona** i włącza się po jawnej zgodzie z opisem, co jest wysyłane.
- Uwaga: darmowy poziom (free tier) Gemini API może pozwalać Google na użycie danych do ulepszania usług. Użytkownik musi o tym wiedzieć, a w opisie wskazujemy płatny poziom jako opcję bardziej prywatną.
- Anonimizacja przed zapisem w `localStorage` nie jest potrzebna, bo dane i tak zostają na telefonie; anonimizujemy dopiero na wyjściu, przed wysłaniem.

## Konsekwencje
+ Aplikacja zawsze działa, LLM jest dodatkiem. Brak naszego serwera i kosztów. Odpowiedzialność za konto i klucz jest po stronie użytkownika.
− Użytkownik musi sam założyć klucz (próg wejścia). Dwa silniki to więcej kodu i testów. Jakość planu z LLM trudna do zagwarantowania, stąd walidacja.
− Jeśli „serce aplikacji” ma się opierać na LLM, ryzyko jakości (R5) rośnie. Użytkownik zaakceptował ten kompromis.

## Odrzucone na start
Hostowany przez nas darmowy, kolejkowany LLM: koszt, utrzymanie, a przede wszystkim robi z nas **procesora danych** zdrowotnych (obowiązki umowne, rejestr przetwarzania, ewentualna ocena skutków). Do rozważenia dopiero po przeglądzie prawnym. Solver z ograniczeniami (np. OR-Tools): lepsze optimum, ale ciężki w aplikacji mobilnej.
