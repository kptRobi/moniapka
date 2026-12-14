# Przegląd prawny – Planer życia

**Stan na 2026-12-13.** Wersja robocza do konsultacji.

> **To nie jest porada prawna.** Dokument przygotował asystent AI na podstawie publicznie dostępnych źródeł (linki w każdym pliku). Przepisy i regulaminy się zmieniają, a część wniosków to interpretacja. Punkty oznaczone **[DO KONSULTACJI]** warto omówić z prawnikiem (RODO / IT / prawo autorskie) przed publicznym wydaniem aplikacji. Jeśli aplikacja ma być tylko dla Ciebie i najbliższych, ryzyko jest dużo mniejsze (patrz „Dwa scenariusze”).

## Spis plików
| Plik | Temat |
|---|---|
| [action-list.md](action-list.md) | **Lista działań przed publikacją** (najważniejszy plik) |
| [input-screenshots-voice.md](input-screenshots-voice.md) | Wejście: język naturalny, zrzuty ekranu, głos (STT) |
| [data-sources-and-apis.md](data-sources-and-apis.md) | Regulaminy: Gemini API, Gemini Nano (Kalendarz Google: zarchiwizowane, poza zakresem) |
| [gdpr.md](gdpr.md) | RODO: dane zdrowotne, zgoda, anonimizacja, role |
| [google-play.md](google-play.md) | Polityki Google Play: Data safety, zdrowie, AI, alarmy, konto deweloperskie |
| [copyright-and-regulation.md](copyright-and-regulation.md) | Prawo autorskie, znaki, wyrób medyczny, AI Act |

## Dwa scenariusze
1. **Użytek własny / grono znajomych** (instalacja z pliku APK lub test wewnętrzny, kilka osób): większość wymagań sklepu i weryfikacji Google odpada, a RODO w dużej mierze nie dotyczy Ciebie jako autora (patrz [gdpr.md](gdpr.md)).
2. **Publiczna publikacja w Google Play**: pełna lista z [action-list.md](action-list.md).

## Najważniejsze wnioski (5 punktów)
1. **Regulamin Gemini API jest ostrzejszy, niż zakładał ADR-0003.** Obecna wersja (obowiązuje od 2026-03-23) mówi m.in.: tylko 18+, zakaz używania w „poradach medycznych”, w UE/EOG/UK/Szwajcarii dla aplikacji udostępnianych użytkownikom dozwolone są wyłącznie usługi płatne (ze szczegółowymi zasadami danych płatnych), a w usługach bezpłatnych poza tymi regionami dane mogą służyć do ulepszania produktów Google, ze sprawdzaniem przez ludzi. Model BYOK z darmowym kluczem w Polsce wymaga więc doprecyzowania **[DO KONSULTACJI]**.
2. **Nazwy leków i wizyt nie mogą opuszczać telefonu** (anonimizacja z ADR-0003 jest właściwym kierunkiem). Dodatkowo: godziny przyjmowania leków powinny być ustalane przez silnik, nigdy przez LLM.
3. **Zrzuty ekranu i głos to nowe ryzyka.** Obraz może zawierać dane zdrowotne i dane osób trzecich, a nie da się go w pełni zanonimizować, więc potrzebne są osobna zgoda, podgląd z możliwością zamazania i ostrzeżenie przed każdą wysyłką ([input-screenshots-voice.md](input-screenshots-voice.md)). Mikrofon wymaga zgody i uczciwej informacji, dokąd trafia dźwięk. Integracja z Kalendarzem Google jest poza zakresem.
4. **Google Play**: potrzebna polityka prywatności pod adresem URL, formularz Data safety, deklaracja aplikacji zdrowotnych, deklaracja dokładnych alarmów, a dla nowego konta osobistego test zamknięty (12 testerów przez 14 dni).
5. **Aplikacja nie może przedstawiać się jako wyrób medyczny ani dawać porad medycznych.** Przypomnienia wpisane przez użytkownika są poza regulacją, o ile nie dodamy zaleceń dawkowania.

## Słowniczek
- **Administrator danych (kontroler)** – ten, kto decyduje, po co i jak przetwarzane są dane osobowe. Ma najwięcej obowiązków w RODO.
- **Podmiot przetwarzający (procesor)** – ten, kto przetwarza dane na zlecenie administratora.
- **Dane szczególnej kategorii (art. 9 RODO)** – m.in. dane o zdrowiu. Co do zasady zakaz przetwarzania, z wyjątkami, np. wyraźna zgoda.
- **Wyłączenie domowe (art. 2 ust. 2 lit. c)** – RODO nie dotyczy osoby, która przetwarza dane wyłącznie w celach osobistych lub domowych.
- **BYOK** – „bring your own key”: użytkownik używa własnego klucza API.
- **DPIA (ocena skutków, art. 35)** – formalna ocena ryzyka, wymagana przy przetwarzaniu wysokiego ryzyka (np. dane zdrowotne na dużą skalę).
- **Data safety** – formularz w Google Play, w którym deklarujesz, jakie dane zbiera i udostępnia aplikacja.
- **Wyrób medyczny (MDR)** – oprogramowanie z celem medycznym (diagnoza, leczenie) podlega unijnej regulacji i certyfikacji.
