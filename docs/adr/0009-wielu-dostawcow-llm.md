# ADR-0009: Model językowy od dowolnego dostawcy (własny klucz)
**Status:** Zaakceptowana (decyzja Roberta z 2026-12-15: nie zamykamy się na jednego dostawcę)

## Kontekst
[ADR-0003](0003-algorytm-planowania.md) mówi: LLM tłumaczy, solver układa. [ADR-0008](0008-architektura-modulowa.md) każe trzymać moduły za interfejsami. Rynek modeli zmienia się szybko (nowe modele, ceny, warunki), więc aplikacja nie może zależeć od jednego dostawcy.

## Decyzja
1. **Jeden kontrakt:** `LanguageModel` (tekst → tekst) w silniku. Wszystko powyżej (`LlmTranslator`: znaczniki z `Redactor`, walidacja odpowiedzi, powrót do reguł, propozycja do zatwierdzenia) jest wspólne i nie wie, kto odpowiada.
2. **Adapter na dostawcę** w `app/.../llm`: dziś `GeminiModel`, `AnthropicModel`, `OpenAiModel` (zwykłe REST, bez SDK, ~20 linii każdy). Klasa `OpenAiModel` ma zmienny adres bazowy, więc obsłuży też dostawców z tym samym formatem (to dopiero do dodania w ustawieniach, gdy będzie potrzebne).
3. **Wybór użytkownika:** dostawca, nazwa modelu (do zmiany, bo dostawcy je wymieniają) i własny klucz, zapisane razem jako jeden zaszyfrowany wpis (Keystore). Zgoda na wysyłanie tekstu jest wymagana przy włączeniu i dotyczy wybranego dostawcy.
4. **Dodanie dostawcy** = wpis w `LlmProvider`, nowa klasa adaptera, jedna gałąź w `LlmConfig.create()` i test adaptera. Nic poza tym.
5. **Zasady stałe niezależnie od dostawcy:** do modelu idą tylko znaczniki zamiast nazw leków i wizyt (ADR-0006), model nie ma typu „lek” i nie ustala godzin leków, odpowiedź jest walidowana jak dane z zewnątrz, a błąd lub brak sieci oznacza powrót do reguł offline.

## Konsekwencje
+ Wymiana lub dodanie dostawcy to mała, odizolowana zmiana; jakość i koszt wybiera użytkownik.
− Różne warunki dostawców (retencja danych, darmowy vs płatny klucz, region) zostają po stronie użytkownika; dialog tylko o tym przypomina. Domyślne nazwy modeli trzeba okresowo sprawdzać.
− Gemini Nano (na urządzeniu) to osobny adapter bez klucza, planowany osobno.
