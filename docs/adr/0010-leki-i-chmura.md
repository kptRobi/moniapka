# ADR-0010: Leki w oknie tekstowym (chmura) i osobna ścieżka offline
**Status:** Zaakceptowana (decyzja Roberta z 2026-12-15). Zmienia punkt 7 w [ADR-0006](0006-prywatnosc-anonimizacja.md).

## Kontekst
ADR-0006 zakładał, że nazwy i godziny leków nigdy nie pochodzą z modelu. W praktyce użytkownik chce wpisać w jedno okienko zdanie w rodzaju „dodaj magnez o 21 w poniedziałki i piątki”, a rozdzielanie takich zdań na „bezpieczne” i „zdrowotne” jest zawodne i męczące.

## Decyzja
1. **Zwykłe okienko obsługuje wszystko, także leki.** Gdy włączone jest AI (własny klucz, [ADR-0009](0009-wielu-dostawcow-llm.md)), tekst idzie do wybranego dostawcy. Znane nazwy leków i wizyt nadal zamieniamy na znaczniki, ale **nowa, jeszcze nieznana nazwa leku wpisana w oknie może wyjść do chmury**. To ryzyko jest świadomie zaakceptowane.
2. **Użytkownik jest o tym uprzedzony** stałym komunikatem pod okienkiem, dopóki AI jest włączone, oraz zgodą przy włączaniu AI.
3. **Osobna ścieżka offline:** przycisk „Dodaj lek (offline, bez AI)” to zwykły formularz, który nie woła żadnego modelu i nic nie wysyła z telefonu. Test pilnuje, że ta ścieżka nie dotyka tłumacza.
4. **Lek jest zwykłą zmianą w propozycji** (`Change.AddMedication`: nazwa, dni, godzina, lek lub suplement). Nic nie trafia do planu ani do alarmów bez zatwierdzenia przez użytkownika; po zatwierdzeniu alarmy ustawiają się tak jak przy formularzu.
5. **Odpowiedź modelu o leku jest walidowana** jak każda inna (nazwa, godzina, dni, nieznane znaczniki = odrzucenie całości). Model nie dostaje zgody na „wymyślanie” leków: prompt każe dodawać je tylko, gdy użytkownik wprost je podał.

## Konsekwencje
+ Jedno proste okienko, a kto chce pełnej prywatności, ma jeden wyraźny przycisk.
− Nazwa nowego leku wpisana w okienku przy włączonym AI trafia do dostawcy. Ograniczamy to komunikatem, nie technicznie. Gemini Nano (na urządzeniu) pozostaje opcją, której nie zakładamy.
