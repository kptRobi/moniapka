# ADR-0011: Zrzuty ekranu: lokalny OCR albo obraz do chmury
**Status:** Zaakceptowana (decyzja Roberta z 2026-12-15; uzupełnia [ADR-0006](0006-prywatnosc-anonimizacja.md) pkt 5)

## Kontekst
Użytkownik chce wrzucać zrzuty grafików i zaproszeń i dostawać z nich propozycję zmian. Zrzut może zawierać dane osobowe, nazwy leków i wizyt. Tak jak przy lekach w oknie tekstowym ([ADR-0010](0010-leki-i-chmura.md)) dajemy wybór między pełną prywatnością a wygodą.

## Decyzja
Po wybraniu zrzutu użytkownik wybiera jedną z dwóch ścieżek. **Domyślna jest offline.**
1. **Offline (lokalny OCR):** ML Kit rozpoznaje tekst na telefonie (model w APK, bez Play Services i bez sieci). Użytkownik widzi odczytany tekst i może go poprawić, a każda linia przechodzi przez lokalne reguły (`LineTranslator` + `RuleTranslator`). Linie, których nie rozumiemy, są wyliczone w komunikacie, nie znikają po cichu. Jeśli AI jest włączone, jest dodatkowy przycisk „Przez AI (tekst do chmury)”, który wysyła **sam tekst** (ze znacznikami zamiast znanych nazw), tak jak okno tekstowe.
2. **Chmura (obraz):** ścieżka widoczna tylko wtedy, gdy użytkownik włączył własnego dostawcę. Obraz idzie do multimodalnego modelu (Gemini, Claude albo OpenAI, [ADR-0009](0009-wielu-dostawcow-llm.md)). Przed wysyłką: stały, wyraźny komunikat, **możliwość zaczernienia fragmentów palcem** (czerń jest wypalana w kopii obrazu, oryginał zostaje) i osobna zgoda na każdą wysyłkę. Odpowiedź przechodzi tę samą walidację co przy tekście; przy błędzie nie ma zapasu i użytkownik wraca do trybu offline lub ręcznego dodawania.
3. **Zrzut nie jest zapisywany:** obraz czytamy do pamięci (limit 20 MB, zmniejszenie do 1600 px), nie trafia na dysk ani do cache i znika po zamknięciu okna.
4. **Wynik zawsze jest propozycją** do zatwierdzenia, jak każde inne wejście.

## Ryzyka ścieżki chmurowej (świadomie zaakceptowane)
- **Obrazu nie da się zanonimizować znacznikami.** Zrzut może zawierać imiona i nazwiska, adresy, nazwy leków, lekarzy i przychodni. Ochroną jest tylko ręczne zaczernienie i zgoda użytkownika; to, co przeoczy, trafi do dostawcy.
- Dostawca widzi obraz i adres IP; warunki (retencja, wykorzystanie danych przy darmowym kluczu, region) zależą od dostawcy i klucza.
- Metadane i niewidoczne fragmenty: wysyłamy ponownie zakodowany JPEG bez metadanych EXIF, ale to, co widać na ekranie, widać też modelowi.
- OCR offline też bywa błędny (polskie znaki, tabele, ciemne motywy); dlatego pokazujemy odczyt do poprawy i nic nie wchodzi do planu bez zatwierdzenia.

## Konsekwencje
+ Kto chce prywatności, ma pełną ścieżkę bez sieci; kto chce wygody, wybiera ją świadomie.
− Dodatkowy rozmiar APK (model OCR, kilka MB) i zależność od ML Kit; jakość OCR gorsza niż multimodalnego LLM na skomplikowanych grafikach.
