# Desmoxan Kalendarz – aplikacja na Androida

Prosta aplikacja do kuracji Desmoxanem (25 dni) z alarmem jak w budziku.

## Co robi

- **Start:** wybierasz pierwszy dzień kuracji → aplikacja układa plan na 25 dni
  (6 tabl. w dniach 1–3, 5 w dniach 4–12, 4 w dniach 13–16, 3 w dniach 17–20, 2 w dniach 21–24, 1 w dniu 25)
  z godzinami jak w papierowym kalendarzu.
- **Alarm jak budzik:** o godzinie tabletki telefon dzwoni i wibruje (także na zablokowanym ekranie):
  - zielony **„✓ TABLETKA WZIĘTA”**,
  - **„Pomiń – dodaj na koniec dnia”** – tabletka przesuwa się na 3 godz. po ostatniej tabletce dnia
    (np. pominięta 17:00 przy ostatniej o 20:00 → 23:00).
  - Te same przyciski są w powiadomieniu.
- **Planowanie z góry (np. drzemka):** w widoku dnia przy każdej tabletce jest przycisk
  **„Na koniec dnia”** – przesuwasz ją, zanim alarm zadzwoni.
- **Edycja godzin:** dotknij godziny → wybierz nową → **„Tylko ten dzień”** albo
  **„Wszystkie dni z 5 tabletkami”** (itd.).
- **Ustawienia (⋮ / „Ustawienia”):** data startu, ile godzin przesuwać pominiętą tabletkę (domyślnie 3),
  domyślne godziny dla 6/5/4/3/2/1 tabletek, test alarmu, uprawnienia, start od nowa.
- Po restarcie telefonu alarm ustawia się sam.

## Jak zrobić plik APK – sposób A: Android Studio (na komputerze)

1. Zainstaluj **Android Studio** (darmowe): https://developer.android.com/studio
2. Uruchom je → **Open** → wskaż folder `DesmoxanKalendarz`.
3. Poczekaj, aż na dole skończy się „Gradle sync” (za pierwszym razem kilka minut – pobiera narzędzia).
   Jeśli zaproponuje aktualizację wtyczki Gradle (AGP) – możesz kliknąć „Upgrade”, nie jest to konieczne.
4. Menu **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
5. Po chwili pojawi się dymek „APK(s) generated” → kliknij **locate**.
   Plik: `app\build\outputs\apk\debug\app-debug.apk`.

Jeśli wyskoczy jakiś błąd, zapisz jego treść – pomoże w naprawie.

## Sposób B: bez instalowania czegokolwiek (GitHub)

1. Utwórz nowe repozytorium na GitHubie i wgraj do niego zawartość folderu `DesmoxanKalendarz`.
2. Zakładka **Actions** → „Zbuduj APK” zbuduje się automatycznie.
3. Po zakończeniu (zielony ptaszek) na dole strony w **Artifacts** pobierz `Desmoxan-Kalendarz-APK`
   (to ZIP, w środku `app-debug.apk`).

## Instalacja na telefonie

1. Skopiuj `app-debug.apk` na telefon (kabel, Dysk Google, mail do siebie).
2. Otwórz plik na telefonie → zezwól na „instalowanie z nieznanych źródeł” dla aplikacji, z której otwierasz.
   Play Protect może ostrzec, że aplikacja jest nieznana – to normalne dla własnych aplikacji („Zainstaluj mimo to”).
3. Przy pierwszym uruchomieniu **zezwól na powiadomienia** – bez nich alarm nie zadzwoni.
4. W **Ustawieniach** aplikacji:
   - kliknij **„Testuj alarm (za 10 sekund)”** i zablokuj ekran – sprawdzisz, czy działa,
   - **„Optymalizacja baterii”** → ustaw dla „Desmoxan Kalendarz” **bez ograniczeń**
     (ważne na Xiaomi, Samsung, Huawei, Oppo – inaczej system może blokować alarmy).
   - Jeśli na ekranie głównym aplikacji pojawi się pomarańczowe ostrzeżenie – kliknij przycisk w nim.

## Ważne

Aplikacja to przypominajka – nie zastępuje ulotki ani zaleceń lekarza/farmaceuty.
Według ulotki palenie trzeba całkowicie rzucić najpóźniej 5. dnia kuracji.
