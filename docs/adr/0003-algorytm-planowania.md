# ADR-0003: Algorytm planowania
**Status:** Zaakceptowana kierunkowo (Robert, 2026-12-14, po researchu podobnych rozwiązań). Szczegóły integracji z Gemini czekają na przegląd prawny.

## Kontekst
Plan ma sam optymalizować czas: w dzień z 3 godzinami wolnego pasuje trening, we wtorek z pół godziną lepiej 15 minut włoskiego. Użytkownik chce mówić do aplikacji po ludzku („po pracy nie mam siły na trening”) i korzystać z modelu językowego (LLM), a dane o lekach i wizytach to dane o zdrowiu (art. 9 RODO).

Pierwsza wersja tej decyzji (2026-12-13) zakładała, że **LLM układa plan**, a solver go tylko sprawdza. Research z 2026-12-14 pokazał, że lepiej działa podział odwrotny:
- W benchmarku TravelPlanner sam LLM dawał poprawny plan w ok. 10% zadań, a LLM zamieniający opis na ograniczenia + solver w 93,9% ([arXiv 2404.11891](https://arxiv.org/abs/2404.11891)).
- MeetMate (Microsoft, [arXiv 2312.06908](https://arxiv.org/abs/2312.06908)): LLM zamienia każde życzenie na regułę z wagą, solver ocenia terminy. Preferencje wychodzą dopiero, gdy użytkownik widzi propozycje; potrzebne są krótkie wyjaśnienia „dlaczego tu”.
- Motion i FlowSavvy, najbliższe komercyjne aplikacje, planują silnikiem opartym na regułach (terminy, priorytety, godziny planowania, minimalna długość kawałka), a AI jest u nich warstwą wejścia.

## Decyzja: „LLM tłumaczy, solver układa”
1. **Solver jest jedynym planistą.** Zawsze on układa tydzień, offline, bez sieci. Uwzględnia reguły twarde (nie wolno) i miękkie (lepiej, z wagą).
2. **LLM jest tłumaczem i koordynatorem.** Zamienia tekst użytkownika (i tekst ze zrzutu po lokalnym OCR) na listę **zmian** w formacie JSON według stałego schematu: te same zmiany, które tworzy ręczna edycja (`Change` z PR #7: dodaj/przenieś/usuń wydarzenie, dodaj/usuń cel), plus zmiany reguł (`AddRule`, `RemoveRule`). LLM nie zwraca planu ani godzin leków.
3. **Każda zmiana przechodzi przez zatwierdzenie.** Zmiany z LLM trafiają na kartę propozycji z opisem po polsku („Zrozumiałem: trening nie po pracy. OK?”). Po akceptacji solver układa nowy plan, a **różnice względem obecnego planu** (przesunięte i nowe bloki) też są pokazywane do zatwierdzenia. Plan zmienia się dopiero po akceptacji użytkownika (decyzja Roberta, 2026-12-14).
4. **Stabilność planu.** Bloki z dziś i z przeszłości są zamrożone. Solver dostaje karę punktową za każde przesunięcie bloku względem zatwierdzonego planu, żeby nie przestawiać tygodnia przy każdej drobnej zmianie (lekcja z Motion).
5. **Walidacja odpowiedzi LLM:** zgodność ze schematem, tylko znane znaczniki (`Redactor.unknownTokens`, ADR-0006), zakresy godzin i dni. Odpowiedź niezgodna jest odrzucana w całości.
6. **LLM wołany tylko przy zmianie życzeń**, nie przy każdym planowaniu. Reguły są zapisane lokalnie i działają bez sieci, więc limity darmowego poziomu i brak internetu nie blokują planowania.

### Źródła zmian (wymienne moduły, patrz [ADR-0008](0008-architektura-modulowa.md))
Wszystkie implementują jeden interfejs (roboczo `RuleTranslator`: tekst → `List<Change>`), wybierane w tej kolejności, z automatycznym przejściem do następnego:
1. **Formularz bez LLM** (zawsze dostępny, domyślny): reguły wybierane z listy, np. pora dnia dla celu, „nie po wydarzeniu kategorii X”, preferowane dni, maksimum rzeczy w dniu.
2. **Gemini Nano na telefonie** (ML Kit GenAI Prompt API, beta): darmowo i offline, tylko na wybranych telefonach. Wystarcza do tłumaczenia jednego zdania na regułę.
3. **Gemini z kluczem użytkownika (BYOK)**: opcja „tryb zaawansowany” dla chętnych. Zwykłe zapytanie REST z wymuszonym schematem JSON. Firebase AI Logic się nie nadaje, bo używa klucza projektu, nie użytkownika.

### Rodzaje reguł (pierwsza wersja)
| Reguła | Przykład | Rodzaj |
|---|---|---|
| Pora dnia dla celu lub kategorii | włoski rano (7:00–12:00) | miękka z wagą lub twarda |
| Nie bezpośrednio po wydarzeniu kategorii | trening nie po pracy | miękka |
| Preferowane / zakazane dni | rysowanie nie w poniedziałek | miękka lub twarda |
| Maksimum elementów lub minut w dniu | najwyżej 3 rzeczy w dzień roboczy | twarda |
| Rozkład tygodnia | równomiernie vs jak najwcześniej (jak „Balanced / Front-load” w FlowSavvy) | ustawienie |

### Wyjaśnienia
Przy bloku planu krótkie „dlaczego tu” (najważniejsza spełniona reguła) i jawna lista rzeczy, które się nie zmieściły, z podpowiedzią, co poluzować. Przycisk „to mi nie pasuje” przy bloku prowadzi do nowej reguły, a nie tylko do ręcznego przesunięcia.

## RODO i prywatność
- Do LLM idzie tylko tekst życzenia po anonimizacji (znaczniki z ADR-0006) i lista celów z kategoriami (nazwy wrażliwe jako znaczniki). **Nie** wysyłamy wolnych slotów z kalendarza, godzin wizyt ani nazw leków.
- Warstwa LLM jest domyślnie wyłączona i włącza się po jawnej zgodzie.
- **Klucz w UE:** regulamin Gemini API wymaga, by aplikacje udostępniane w EOG korzystały z usług płatnych; pracownik Google potwierdził na forum, że użytkownikom z EOG oferowane są tylko usługi płatne ([wątek](https://discuss.ai.google.dev/t/clarification-on-only-paid-services-for-eea-ch-uk/107860)). W praktyce użytkownik z Polski może musieć podpiąć rozliczenia w Google Cloud. Dlatego klucz nie jest wymogiem, tylko opcją. Do potwierdzenia w przeglądzie prawnym i testem na prawdziwym koncie.
- Godziny i nazwy leków nigdy nie pochodzą z modelu.

## Konsekwencje
+ Plan zawsze poprawny (bez nakładek z definicji), jeden styl wyników niezależnie od źródła, mniej danych wysyłanych na zewnątrz, aplikacja w pełni działa bez klucza.
+ Kontrakt LLM to istniejący format propozycji (`Change` + `ProposalCodec`), więc źródła zmian można dodawać i wymieniać bez ruszania solvera.
− Solver trzeba rozbudować o reguły i punktację (dziś jest zachłanny i nie zna preferencji) oraz o porównanie planów.
− Jakość tłumaczenia przez Nano niepewna; formularz musi być na tyle wygodny, by wystarczał sam.

## Odrzucone
- **LLM jako planista** (pierwsza wersja tej decyzji, też wieloagentowa debata LLM jak w Timebox): niska poprawność, koszt każdego planowania, więcej danych na zewnątrz. Pomysł „kilku recenzentów planu” przejmujemy w wersji deterministycznej: osobne funkcje oceny (równowaga dnia, odpoczynek, terminy) w solverze.
- **Ciężkie solvery** (OR-Tools nie ma oficjalnej wersji na Androida, Timefold jest pisany pod serwery). Własny solver w Kotlinie wystarcza na tydzień z kilkunastoma elementami; [Choco](https://www.choco-solver.org) (Java, BSD) zostaje jako plan B.
- **Hostowany przez nas LLM:** robi z nas podmiot przetwarzający dane zdrowotne.
