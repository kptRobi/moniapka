# Regulaminy źródeł danych i API

Stan na 2026-12-13. Nie jest to porada prawna. Streszczenia z publicznych stron Google, sprawdź wersje źródłowe przed decyzją.

## 1. Gemini API (ścieżka 1 w ADR-0003)
Źródło: [Gemini API Additional Terms of Service](https://ai.google.dev/gemini-api/terms) (obowiązuje od 2026-03-23, aktualizacja 2026-04-28).

| Temat | Co mówi regulamin | Skutek dla Planera |
|---|---|---|
| Usługi bezpłatne (Unpaid) | Google używa przesłanych treści i odpowiedzi do ulepszania produktów i uczenia maszynowego; ludzie mogą je czytać (po odłączeniu od konta). Strona ostrzega: „nie przesyłaj danych wrażliwych, poufnych ani osobowych” | Darmowy klucz tylko dla danych zanonimizowanych; w UI jasne ostrzeżenie |
| Usługi płatne (Paid) | Prompty i odpowiedzi nie służą do ulepszania produktów; krótkie logowanie wyłącznie do wykrywania nadużyć i wymogów prawnych | Płatny klucz tylko jako wzmianka dla zaawansowanych (decyzja Roberta); nie zachęcamy i nie straszymy kosztami |
| EOG, Szwajcaria, UK | Przy udostępnianiu klientów API użytkownikom wolno używać wyłącznie usług płatnych; zasady danych płatnych dotyczą tam wszystkich usług, także darmowych | Dla PL wymaga wyjaśnienia, czy BYOK to „udostępnianie klienta API użytkownikom” **[DO KONSULTACJI]** |
| Wiek | Tylko 18+; klient API nie może być skierowany do osób poniżej 18 lat ani prawdopodobnie przez nie używany | Docelowa grupa 18+, ekran potwierdzenia wieku przy włączaniu AI |
| Medycyna | Zakaz użycia w praktyce klinicznej, do porad medycznych i w sposób wymagający zgody regulatora wyrobów medycznych | LLM nie może sugerować leków ani dawek (C1 z listy działań) |
| Cel użycia | „Cele zawodowe lub biznesowe, nie konsumenckie” | Niejasne dla aplikacji konsumenckiej z własnym kluczem **[DO KONSULTACJI]** |
| Inne | Zakaz omijania zabezpieczeń, budowania konkurencyjnych modeli, reverse engineeringu; zgodność z Prohibited Use Policy | Brak kolizji |

**Wniosek.** Zasady danych zgadzają się z kierunkiem ADR-0003 (anonimizacja, zgoda, domyślnie wyłączone), ale darmowy poziom wiąże się z użyciem danych do ulepszania produktów Google (poza EOG), więc **sama anonimizacja jest tu najważniejszą barierą**. Tekst dla użytkownika zostaje spokojny (domyślnie darmowo, bez nacisku na płatności), a zastrzeżenia prawne zostają w tym katalogu. Dla użytku własnego i znajomych niepewność co do EOG nie blokuje; przed publiczną publikacją **[DO KONSULTACJI]**.

## 2. Gemini Nano / ML Kit GenAI (ścieżka 2)
Źródło: [ML Kit GenAI API Additional Terms](https://developers.google.com/ml-kit/genai-terms).
- Dla klienta 18+; zakaz użycia w poradach medycznych i praktyce klinicznej; funkcje w wersji zapoznawczej nie mogą trafić do produkcji.
- Przetwarzanie na urządzeniu, ale regulamin wymaga informowania użytkowników o przetwarzaniu metryk przez Google.
- Sprawdzić przed wydaniem, czy używane API (Prompt API) jest już stabilne, a nie „preview”.
- Dane pełniejsze (np. nazwy) na tej ścieżce są technicznie możliwe, ale rekomendacja: ta sama zanonimizowana postać, dla prostoty i spójności zgody.

## 3. Kalendarz Google (ARCHIWUM: poza zakresem od 2026-12-14, ADR-0004 zastąpiona)
*Zachowane na wypadek powrotu do tematu; nie wchodzi do listy działań.*

Źródła: [Google APIs Terms of Service](https://developers.google.com/terms) (z 2021-11-09), [API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), [Sensitive scope verification](https://developers.google.com/identity/protocols/oauth2/production-readiness/sensitive-scope-verification).

- **Zakresy kalendarza są „wrażliwe”.** Publiczna aplikacja potrzebuje weryfikacji: publiczna strona domowa, polityka prywatności na tej samej domenie i podlinkowana na ekranie zgody, uzasadnienie każdego zakresu (z wyjaśnieniem, dlaczego węższy nie wystarcza), film demo (OAuth w języku angielskim, nazwa aplikacji, identyfikator klienta w pasku adresu). Weryfikacja może trwać do ok. 10 dni.
- **Bez weryfikacji**: aplikacja w trybie testowym ma limit użytkowników i ograniczoną ważność tokenów odświeżania; to wystarcza do użytku własnego (scenariusz 1).
- **Zasada „Limited Use”**: dane z Google (także zanonimizowane i pochodne) wolno używać tylko do funkcji widocznych dla użytkownika, nie wolno ich sprzedawać, przekazywać do reklamy ani ujawniać innym bez zgody. Człowiek może je czytać tylko za zgodą użytkownika lub z przyczyn bezpieczeństwa/prawnych. Polityka nie opisuje wprost przekazywania do modeli AI **[DO KONSULTACJI]**: ostrożnie, **dane z kalendarza trafiają do LLM wyłącznie jako zanonimizowane wolne sloty i za zgodą**, nigdy tytuły ani opisy.
- Poświadczenia deweloperskie nie mogą być w kodzie open source (ToS 4(b)(1)). Klient OAuth na Androida nie ma sekretu (identyfikuje go nazwa pakietu i odcisk podpisu), więc to nie blokuje, ale **nie commitujemy żadnych sekretów**.
- ToS: nie sugerować partnerstwa z Google (6(c)); nie ujawniać cudzych niepublicznych treści bez zgody (5(c)); Google może zmieniać warunki (30 dni od ogłoszenia) i zawieszać dostęp.
- **Dane osób trzecich**: wydarzenia mogą zawierać nazwiska i adresy uczestników. Pobieramy tylko czas i zajętość (C3).

### Wariant bez OAuth: systemowy dostawca kalendarza
Android udostępnia kalendarze zsynchronizowane na telefonie (w tym Google) przez uprawnienie `READ_CALENDAR`. To omija weryfikację OAuth i ogranicza zależność od regulaminu API Google, kosztem: brak zapisu do chmurowego kalendarza „Planer” bez dodatkowej pracy i uprawnienie widoczne w Data safety. Rekomendacja do wdrożenia wariantu A z ADR-0004 (zaakceptowany): **odczyt przez dostawcę kalendarza**, OAuth tylko dla zapisu do kalendarza „Planer”. **Do sprawdzenia** w polityce Play, czy `READ_CALENDAR` wymaga dodatkowej deklaracji dla tej kategorii aplikacji (na stronie Health apps jest wymieniony jako uprawnienie wymagające widocznego ujawnienia i zgody).

## 4. Co monitorować
Wersje regulaminów mają daty. Raz na kwartał sprawdzić: Gemini API terms, ML Kit GenAI terms, Google API Services User Data Policy, polityki Play.
