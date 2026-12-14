# Wejście od użytkownika: język naturalny, zrzuty ekranu, głos

Stan na 2026-12-14. Nie jest to porada prawna. Dotyczy decyzji Roberta: użytkownik opisuje potrzeby własnymi słowami (opcjonalnie głosem), może wrzucić zrzut ekranu grafiku/spotkań z opisem, co z nim zrobić, może też zmieniać plan ręcznie; **wynik to propozycja planu, którą użytkownik zatwierdza** przed dodaniem do planu dnia/tygodnia/miesiąca. Integracja z Kalendarzem Google jest poza zakresem (ADR-0004: zastąpiona).

## 1. Zrzuty ekranu i zdjęcia
**Ryzyko.** Zrzut grafiku, wiadomości czy kalendarza może zawierać: dane o zdrowiu użytkownika (art. 9 RODO), **dane osobowe osób trzecich** (imiona i nazwiska współpracowników, pacjentów, rodziny, numery telefonów), a nawet twarze. W przeciwieństwie do zanonimizowanych slotów z ADR-0003, **obrazu nie da się niezawodnie zanonimizować automatycznie**, a wysłanie go do Gemini oznacza przekazanie całej zawartości Google.

**Wnioski i zalecenia:**
1. **Osobna, wyraźna zgoda na wysyłanie obrazów** (inna niż na tekst), z opisem: „Obraz zostanie wysłany w całości do Google (Gemini), razem z tym, co na nim widać”. Wycofywalna w ustawieniach.
2. **Ostrzeżenie przed każdą wysyłką** z podglądem obrazu i możliwością **przycięcia lub zamazania** fragmentów (imiona, numery, dane zdrowotne) przed wysłaniem. Nie wysyłamy nic bez kliknięcia „Wyślij”.
3. **Preferować przetwarzanie lokalne**: rozpoznanie tekstu na telefonie (OCR, np. ML Kit) i wysłanie do LLM tylko tekstu po lokalnym ukryciu znanych nazw (z listy leków, specjalistów, osób wpisanych w aplikacji). To ogranicza ryzyko, ale **nie gwarantuje anonimizacji**, więc komunikat nie może obiecywać „pełnej anonimowości”.
4. **Nie zapisywać zrzutów** po przetworzeniu, usuwać metadane (EXIF, lokalizacja), nie robić kopii zapasowych obrazów w chmurze.
5. **Dane osób trzecich**: użytkownik przetwarzający cudze dane w celach czysto osobistych (np. własny grafik pracy) mieści się zwykle w wyłączeniu domowym (art. 2 ust. 2 lit. c RODO), ale **przekazanie ich innemu podmiotowi (Google) dokłada ryzyko** i uzasadnia ostrzeżenie w punkcie 2 **[DO KONSULTACJI]**.
6. **Darmowy klucz Gemini:** regulamin ostrzega, by nie przesyłać danych osobowych i wrażliwych do usług bezpłatnych (poza EOG dane mogą służyć do ulepszania produktów, także z udziałem ludzi). Dla obrazów to **najmocniejszy argument za wyjaśnieniem tematu** z prawnikiem/Google przed publiczną publikacją **[DO KONSULTACJI]**; patrz [data-sources-and-apis.md](data-sources-and-apis.md). Przy użytku własnym i znajomych nie blokuje, ale ostrzeżenie w UI zostaje.
7. **Gemini Nano**: jeśli model na telefonie obsługuje obraz, przetwarzanie lokalne jest bezpieczniejsze; przed założeniem tego w projekcie **sprawdzić** dostępność wejścia obrazowego w używanym API (nie potwierdzone w tym przeglądzie).

## 2. Tekst w języku naturalnym
- Wpisany tekst też może zawierać dane zdrowotne i nazwy własne („biorę X o 8, wizyta u Y we wtorek”). Przy tekście stosujemy tę samą zasadę co w ADR-0003: **lokalne ukrycie znanych nazw przed wysyłką** (z listy w aplikacji) i jasna informacja, że nieznane nazwy w treści mogą zostać wysłane. Użytkownik widzi, co zostanie wysłane.
- **Leki:** godzin przyjmowania nie ustala model (regulamin Gemini zabrania porad medycznych). Jeśli użytkownik poda lek i godzinę, aplikacja tylko to **zapisuje** jako wpis użytkownika, bez rekomendacji i bez „poprawiania” dawek; wpis leku zawsze wymaga potwierdzenia.

## 3. Mikrofon i rozpoznawanie mowy (STT)
- Uprawnienie `RECORD_AUDIO` jest uprawnieniem czasu działania (prośba przy pierwszym użyciu). Polityka Play dla aplikacji zdrowotnych wymienia **mikrofon** wśród uprawnień wymagających widocznego ujawnienia i wyraźnej zgody ([Health apps policy](https://support.google.com/googleplay/android-developer/answer/13996367)).
- **Gdzie trafia dźwięk?** Rozpoznawanie mowy w Androidzie może działać w usłudze systemowej (często w chmurze, zależnie od telefonu i ustawień) albo lokalnie, jeśli urządzenie ma rozpoznawanie na urządzeniu. **Nie zweryfikowano tego w oficjalnej dokumentacji w tym przeglądzie**, więc przed wdrożeniem: sprawdzić, czy użyty mechanizm wysyła dźwięk poza telefon, i opisać to szczerze w zgodzie i polityce prywatności. Rekomendacja: **preferować rozpoznawanie na urządzeniu**, jeśli jest dostępne; w przeciwnym razie informacja „Twój głos może być przetwarzany przez usługę rozpoznawania mowy Google”.
- **Nie zapisujemy nagrań.** Dźwięk jest zamieniany na tekst, tekst pokazujemy użytkownikowi do poprawy, dopiero potem trafia do planowania (tak samo jak wpisany ręcznie).
- Głos jest daną osobową; nagrywamy tylko po wyraźnym naciśnięciu przycisku, ze wskaźnikiem nagrywania, bez nasłuchu w tle.
- **Data safety**: jeśli dźwięk lub obraz opuszcza telefon (do Google), zadeklarować odpowiednie typy danych (np. zdjęcia, nagrania głosu; nazwy dokładnie wg formularza) oraz ich cel. Dla wejścia przetwarzanego tylko lokalnie deklaracja zwykle nie jest potrzebna ([Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)).

## 4. Zatwierdzanie planu i bezpieczeństwo treści
- **Zatwierdzenie przez użytkownika przed dodaniem do planu** to kluczowa ochrona: model nic nie wpisuje sam. Aplikacja pokazuje propozycję (co dodano, zmieniono, usunięto), a silnik waliduje kolizje.
- **Treść ze zrzutu to dane, nie polecenia**: obraz lub wklejony tekst może zawierać instrukcje do modelu (tzw. prompt injection). Model tylko proponuje zmiany w planie w ustalonym formacie, a silnik odrzuca wszystko spoza niego i nic się nie zmienia bez zatwierdzenia.
- **Treści AI w Google Play:** pole do wpisywania poleceń dla AI zbliża aplikację do zakresu [polityki AI-Generated Content](https://support.google.com/googleplay/android-developer/answer/14094294) (aplikacje generujące treści z tekstowych poleceń). Plan to nie czat, ale **dodać przycisk „Zgłoś problem z propozycją”** i filtr odpowiedzi poza tematem planowania; ocenić zakres przed publikacją.
- **AI Act:** oznaczenie „propozycja przygotowana przez AI” w UI (patrz [copyright-and-regulation.md](copyright-and-regulation.md)).
- Wiek 18+ (Gemini), ekran potwierdzenia przy włączaniu funkcji AI.

## 5. Dostępność
Wejście głosowe i łatwa ręczna edycja są też dobrą praktyką dostępności; osobnej regulacji dla tej aplikacji nie stwierdzono w tym przeglądzie.
