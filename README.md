# Desmoxan Kalendarz

Prosta aplikacja na Androida, która prowadzi przez 25-dniową kurację Desmoxanem (cytyzyna)
i przypomina o każdej tabletce alarmem jak w budziku.

## Funkcje

- **Plan kuracji z jednego kliknięcia** – wybierasz pierwszy dzień, a aplikacja układa plan na 25 dni:

  | Dni | Tabletek dziennie | Domyślne godziny |
  |---|---|---|
  | 1–3 | 6 | 08:00, 11:00, 14:00, 17:00, 20:00, 23:00 |
  | 4–12 | 5 | 08:00, 11:00, 14:00, 17:00, 20:00 |
  | 13–16 | 4 | 08:00, 12:00, 16:00, 20:00 |
  | 17–20 | 3 | 10:00, 15:00, 20:00 |
  | 21–24 | 2 | 10:00, 20:00 |
  | 25 | 1 | 15:00 |

- **Alarm jak budzik** – dzwoni i wibruje w pętli, także na zablokowanym ekranie. Do wyboru:
  - **✓ Tabletka wzięta**,
  - **Pomiń – dodaj na koniec dnia** – tabletka trafia kilka godzin (domyślnie 3) po ostatniej tabletce dnia.
- **Przesuwanie z wyprzedzeniem** – jeśli wiesz, że o danej porze nie weźmiesz tabletki (np. drzemka),
  przesuwasz ją na koniec dnia jeszcze przed alarmem.
- **Prosta edycja godzin** – dotknij godziny i zmień ją **tylko dla tego dnia** albo
  **dla wszystkich dni z tą samą liczbą tabletek**.
- **Cofanie** odhaczonych i przesuniętych tabletek.
- Alarm wraca po restarcie telefonu, aktualizacji aplikacji i zmianie czasu.
- Bez internetu, bez kont, bez reklam – dane zostają na telefonie.

## Instalacja

1. Pobierz plik APK z zakładki **Actions** (ostatni udany przebieg → sekcja **Artifacts**)
   i rozpakuj ZIP.
2. Otwórz `app-debug.apk` na telefonie i zezwól na instalację z tego źródła.
3. Przy pierwszym uruchomieniu zezwól na powiadomienia.
4. W ustawieniach aplikacji użyj **„Testuj alarm (za 10 sekund)”** i wyłącz optymalizację baterii
   dla aplikacji (ważne zwłaszcza na Xiaomi, Samsung, Huawei, Oppo).

Wymagany Android 8.0 lub nowszy.

## Budowanie ze źródeł

- **Android Studio:** otwórz folder projektu → **Build → Generate App Bundles or APKs → Generate APKs**.
- **Wiersz poleceń:** `./gradlew assembleDebug` (JDK 17–21).
- **GitHub Actions:** każdy push automatycznie buduje APK (`.github/workflows/build.yml`).

## Technologia

Java, czysty Android SDK (bez zewnętrznych bibliotek), minSdk 26, targetSdk 34.

## Ważne

Aplikacja jest tylko przypominajką. Nie zastępuje ulotki ani zaleceń lekarza lub farmaceuty.
Zgodnie z ulotką palenie należy całkowicie rzucić najpóźniej 5. dnia kuracji.
