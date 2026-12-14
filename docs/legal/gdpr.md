# RODO (GDPR)

Stan na 2026-12-13. Nie jest to porada prawna. Źródła: [art. 2](https://gdpr-text.com/pl/read/article-2/), [art. 9](https://gdpr-text.com/pl/read/article-9/) RODO, [Wytyczne EROD 07/2020 o administratorze i podmiocie przetwarzającym](https://www.edpb.europa.eu:443/system/files/2023-10/edpb_guidelines_202007_controllerprocessor_final_pl.pdf).

## 1. Jakie dane
Leki, suplementy i wizyty u specjalistów to **dane dotyczące zdrowia** (art. 9 ust. 1), czyli szczególna kategoria. Przetwarzanie jest zakazane, chyba że zachodzi wyjątek, np. **wyraźna zgoda** (art. 9 ust. 2 lit. a). Sam harmonogram „wizyta u X w środę” też może ujawniać stan zdrowia. Zrzuty ekranu mogą dotyczyć osób trzecich (np. imiona w grafiku).

## 2. Kto jest kim (role)
- **Użytkownik przetwarzający własne dane** dla siebie: art. 2 ust. 2 lit. c (**wyłączenie osobiste/domowe**). RODO go nie dotyczy.
- **My jako autor aplikacji.** Motyw 18 mówi, że wyłączenie nie obejmuje tych, którzy dostarczają narzędzia do takiego przetwarzania. Jednak obowiązki administratora ma ten, kto decyduje o celach i środkach **i faktycznie przetwarza dane**. Gdy dane zostają wyłącznie na telefonie i nie mamy do nich dostępu (brak serwera, brak analityki, brak logów), nasza rola jest minimalna, ale **nie jest zerowa w ocenie ostrożnej**: to my projektujemy, co wysyła aplikacja. **[DO KONSULTACJI]**
- **Google (Gemini, ewentualnie usługa rozpoznawania mowy)**: odbiera dane jako odrębny usługodawca na własnych warunkach; przy BYOK umowa jest między użytkownikiem a Google.
- **Jeśli kiedyś postawimy własny serwer** (synchronizacja, hostowany LLM) zostajemy administratorem lub podmiotem przetwarzającym danych zdrowotnych: umowy powierzenia, rejestr czynności, ocena skutków (DPIA, art. 35), prawdopodobnie inspektor/doradca. To zmiana kategorii obowiązków, więc wymaga nowego ADR.

## 3. Zasady, które wdrażamy niezależnie od roli (privacy by design, art. 25)
1. **Minimalizacja i anonimizacja przed wysyłką**: do LLM tylko wolne sloty i cele (np. „cel A, 3×, 20–45 min”), bez nazw leków, wizyt, tytułów, uczestników. Test automatyczny (C2).
2. **Zgoda wyraźna, osobna, wycofywalna**: dla warstwy LLM, dla wysyłania zrzutów ekranu i dla mikrofonu. Opis w prostym języku, co jest wysyłane, do kogo (Google), kiedy, jak wycofać. Wycofanie usuwa klucz.
3. **Dane lokalnie**, szyfrowanie magazynu (Keystore dla klucza; baza w prywatnym katalogu aplikacji; wyłączone kopie zapasowe dla danych wrażliwych albo szyfrowane).
4. **Prawa osoby**: eksport i usunięcie danych w ustawieniach (dostęp, przenoszenie, usunięcie).
5. **Brak analityki i reklam** domyślnie.
6. **Aplikacja tylko dla 18+** (spójnie z regulaminem Gemini).
7. **Zrzuty ekranu i głos**: podgląd, zamazanie, ostrzeżenie, brak zapisu ([input-screenshots-voice.md](input-screenshots-voice.md)). Dane osób trzecich na zrzutach to osobne ryzyko.

## 4. Pseudonimizacja a anonimizacja
Zastąpienie nazwy kodem („cel A”) z kluczem zostającym na telefonie to **pseudonimizacja**, nie anonimizacja w pełnym sensie RODO: dane nadal dałoby się powiązać z osobą, gdyby ktoś miał klucz. Wysyłamy jednak w praktyce tylko strukturę czasu bez wartości identyfikujących, co ryzyko mocno zmniejsza. Nie obiecujemy w komunikatach „pełnej anonimowości”, tylko „bez nazw i tytułów”. Uwaga: wzorzec czasu (np. stałe godziny wizyt) sam może być informacją o zdrowiu przy dużej liczbie powtórzeń **[DO KONSULTACJI]**.

## 5. Transfer poza EOG
Google może przetwarzać dane poza EOG (np. USA). Przy BYOK użytkownik zawiera umowę z Google; w polityce prywatności informujemy o tym transferze i o braku naszego dostępu do danych.

## 6. Dokumenty
Polityka prywatności (pełne info art. 13/14: kto, jakie dane, cel, podstawa, odbiorcy, okres, prawa, kontakt), rejestr czynności (tylko jeśli uznamy się za administratora), treść zgód. Patrz [action-list.md](action-list.md).
