# Prawo autorskie, znaki, wyrób medyczny, AI Act

Stan na 2026-12-13. Nie jest to porada prawna. Poniższe to ocena ryzyka, nie wykładnia.

## 1. Prawo autorskie i prawa pokrewne (PL/UE)
| Obszar | Ocena | Działanie |
|---|---|---|
| **Nasz kod** | Chroniony jako utwór (program komputerowy). Bez licencji nikt nie ma prawa go używać. | Wybrać licencję repozytorium (np. MIT/Apache-2.0 jeśli ma być otwarty, albo „wszelkie prawa zastrzeżone” jeśli zamknięty) |
| **Biblioteki zewnętrzne** (Compose, Room, Kotlin, ewent. OR-Tools) | Zwykle Apache-2.0/MIT; wymagają zachowania informacji o licencji | Ekran „Licencje”, narzędzie do generowania listy w CI (P2) |
| **Treści, które wpisuje użytkownik** (nazwy celów, notatki) | Należą do użytkownika; my nie nabywamy praw, nie wysyłamy na serwer | Brak licencji na treści w regulaminie; dane lokalnie |
| **Wynik LLM (plan)** | W polskim i unijnym prawie autorskim ochrona wymaga twórczego wkładu człowieka; czysto maszynowy wynik zwykle nie jest „utworem”. To obszar nieustalony | Nie rościmy praw do planów; plan to dane użytkownika. Nie obiecujemy „własności” wygenerowanych treści |
| **Zrzuty ekranu i teksty wrzucane przez użytkownika** (grafiki, plany) | Mogą zawierać cudze utwory, teksty i dane osobowe; użytek osobisty użytkownika zwykle nie budzi problemu, ale nie przechowujemy ani nie udostępniamy ich dalej. Prawo sui generis do baz danych tu nie wchodzi | Brak zapisu zrzutów po przetworzeniu ([input-screenshots-voice.md](input-screenshots-voice.md)) |
| **Trenowanie modeli (eksploracja tekstów i danych, TDM)** | Dotyczy trenowania; my nie trenujemy modeli, a regulamin Gemini zakazuje budowania konkurencyjnych modeli | Brak działań; nie zbieramy danych do trenowania |
| **Ikony, grafiki, fonty, dźwięki** | Wymagają licencji (np. Material Icons – Apache-2.0; własne grafiki – własność twórcy) | Rejestr zasobów w `docs/legal/` przy pierwszym wydaniu (P2) |
| **Treści pisane przez AI w opisie sklepu** | Brak szczególnych ograniczeń, ale odpowiadamy za zgodność ze stanem faktycznym | Sprawdzić opisy ręcznie |

Uwaga: polskie przepisy o TDM (implementacja dyrektywy 2019/790) nie były w tym przeglądzie weryfikowane na tekście ustawy. **[DO KONSULTACJI]**, jeśli kiedyś pojawi się trenowanie lub scraping danych.

## 2. Znaki towarowe i marki
- Nie używać w nazwie ani ikonie aplikacji „Google”, „Gemini”. Opis „korzysta z Gemini” jest dopuszczalny, jeśli nie sugeruje partnerstwa z Google.
- Przycisk „Zaloguj się przez Google” tylko według wytycznych marki Google.
- Sprawdzić dostępność nazwy aplikacji w Play i w rejestrze znaków (UPRP/EUIPO) przed wydaniem.

## 3. Wyrób medyczny (MDR)
Źródło: [MDCG 2019-11 (rev. 1)](https://health.ec.europa.eu/document/download/b45335c5-1679-4c71-a91c-fc7a4d37f12b_en).
- O tym, czy oprogramowanie jest wyrobem medycznym, decyduje **deklarowane przeznaczenie** (opis, instrukcja, reklama) i funkcje: diagnoza, leczenie, zalecenia terapeutyczne.
- Samo zapisywanie, przechowywanie i przekazywanie danych albo przypomnienia wpisane przez użytkownika zwykle nie czynią aplikacji wyrobem medycznym. Ryzyko pojawia się przy: sugerowaniu dawek, sprawdzaniu interakcji leków, ocenie objawów, wpływie na urządzenie (np. inhalator).
- **Rekomendacja:** (a) żadnych zaleceń dotyczących leków, (b) godziny wpisuje użytkownik (lub je kopiuje z zaleceń lekarza), (c) LLM nie dotyka leków (zob. [data-sources-and-apis.md](data-sources-and-apis.md): regulamin Gemini zakazuje porad medycznych), (d) zastrzeżenie w aplikacji i w sklepie, (e) odświeżenie oceny przy każdej nowej funkcji zdrowotnej. **[DO KONSULTACJI]**, jeśli powstanie funkcja „sprawdź interakcje” lub „sugeruj dawkę”.

## 4. AI Act (rozporządzenie UE 2024/1689)
Źródło: [omówienie Goodwin](https://www.goodwinlaw.com/en/insights/publications/2026/08/alerts-technology-dpc-eu-ai-act-transparency-obligations-now-in-force).
- Obowiązki przejrzystości z art. 50 (informowanie o kontakcie z AI, oznaczanie treści syntetycznych) obowiązują od 2 sierpnia 2026 (systemy wprowadzone wcześniej mają do 2 grudnia 2026 na oznaczanie).
- Planer **nie jest systemem wysokiego ryzyka** (nie ocenia ludzi, nie dotyczy zatrudnienia, edukacji, zdrowia w sensie klinicznym), a główne obowiązki dotyczące treści syntetycznych spoczywają na dostawcach modeli (Google).
- Dobra praktyka i niski koszt: **oznaczenie w UI „plan zaproponowany przez AI”** i możliwość ręcznej edycji (C7). Nie potwierdzono dokładnego zakresu dla aplikacji, które tylko wykorzystują wynik modelu do układania planu. **[DO KONSULTACJI]** przy publicznym wydaniu.

## 5. Inne przepisy (krótko)
- **Prawa konsumenta**: aplikacja darmowa, bez reklam i płatności, więc obowiązki sklepowe są ograniczone; przy płatnościach lub reklamach dopisać regulamin i informacje konsumenckie.
- **Osoby poniżej 18 lat**: wyłączone przez grupę docelową 18+ (Gemini, Play).
