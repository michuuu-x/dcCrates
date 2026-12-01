# dcCrates

System skrzynek (crate) dla Paper 26.3 z kluczami, animacją otwierania w stylu ruletki,
masowym otwieraniem, hologramami (TextDisplay) oraz w pełni graficznym edytorem w GUI.

## Funkcje

- Fizyczne bloki skrzynek (dowolny materiał) bindowane do lokalizacji w świecie (SQLite).
- Podgląd skrzynki w GUI ("Skrzynka <Nazwa>") z pulą nagród i trzema trybami otwarcia:
  - **LPM** - otwarcie z animacją. Tryb animacji wybierany globalnie w `config.yml`
    (`animation.type: GUI` lub `WORLD`) lub nadpisywany per-skrzynka w edytorze:
    - `GUI` - ruletka w GUI (przewijające się itemy w slotach, kończy się w slocie finałowym),
    - `WORLD` - fizyczna ruletka z encji `ItemDisplay` unoszących się nad blokiem skrzynki:
      rząd itemów przełącza się coraz wolniej (efekt zwolnienia), a finałowa nagroda płynnie
      powiększa się (scale) z towarzyszącymi cząsteczkami i dźwiękiem.
  - **SHIFT + LPM** - otwarcie natychmiastowe, bez animacji,
  - **PPM** - masowe otwieranie: najpierw wybór ilości ("Ile skrzynek otworzyć?"), następnie
    (opcjonalnie, `config.yml` -> `mass-open.confirm-enabled`) ekran potwierdzenia z możliwością
    anulowania, a na końcu ekran "Otwieranie x<n>: <nazwa>" z jednym rzędem animacji na każde
    otwarcie (max 5 naraz). Wszystkie rzędy zatrzymują się jednocześnie w tej samej kolumnie,
    oznaczonej zieloną szybą-znacznikiem pod animacją.
- Klucze jako zwykłe itemy (PDC), niepowiązane z konkretnym materiałem - w pełni konfigurowalne.
- Hologramy nad skrzynkami zbudowane z encji `TextDisplay` (linia = osobna encja).
- System rzadkości nagród (`rarities.yml`) - konfigurowalne poziomy (np. Common, Rare,
  Legendary) z własną nazwą/kolorem, efektem świecenia i **wagą** (do systemu Rarity
  Weights). Przypisywane per-nagroda w edytorze nagrody, automatycznie widoczne jako
  lore i glow wszędzie tam, gdzie nagroda się pokazuje (podgląd, lista nagród, obie
  animacje otwierania).
- **Rarity Weights** - opcjonalny dwuetapowy system losowania (globalnie w `config.yml`
  lub per-skrzynka): najpierw losowana jest rzadkość proporcjonalnie do jej wagi
  (spośród rzadkości faktycznie reprezentowanych w puli danej skrzynki), a dopiero
  potem konkretna nagroda w obrębie tej rzadkości (wg jej indywidualnej szansy).
  Domyślnie wyłączone - bez tego system losuje bezpośrednio wg indywidualnej szansy
  każdej nagrody, tak jak dotychczas.
- **Typy nagród** - każda nagroda może być typu `ITEM` (daje przedmiot, jak dotychczas)
  lub `COMMAND` (wykonuje z konsoli dowolną listę komend, z placeholderem `%player%`,
  np. `eco give %player% 1000`). Ikona nagrody (displayItem) służy zawsze do prezentacji
  w GUI/animacjach, niezależnie od typu.
- Edytor GUI dla adminów: nazwa, klucz, hologram (osobne menu: dodawanie, usuwanie
  pojedynczych linii, czyszczenie wszystkich, przełącznik widoczności), opis skrzyni
  (osobne menu, analogiczne do hologramu), nagrody (osobna lista ze statusem walidacji
  + pełny edytor pojedynczej nagrody: przedmiot [upuść na podgląd, aby zmienić], nazwa,
  typ ITEM/COMMAND, szansa, rzadkość, lista komend, usuwanie), czas animacji, tryb
  animacji (przycisk-przełącznik: domyślny -> GUI ->
  WORLD), wagi rzadkości (przycisk-przełącznik: domyślne -> WŁ. -> WYŁ.), materiał
  bloku (ikona), przedmiot skrzyni (upuść przedmiot na slot, aby ustawić + przełącznik
  stackowania), odrzucenie od bloku (knockback, przycisk-przełącznik), wymaganie
  dodatkowego uprawnienia per-skrzynka (`dccrates.crate.<id>`), komendy wykonywane
  zawsze po otwarciu (niezależnie od nagrody), limity otwierania (cooldown + ilość
  w oknie czasowym), podgląd skrzynki, bindowanie/odpięcie bloku.
- Edytor GUI kluczy: przedmiot (upuść, aby zmienić + PPM przełącza stackowanie),
  przełącznik "wirtualny" (klucz jako licznik w bazie danych zamiast fizycznego
  przedmiotu - nie da się go zgubić ani stradować), powiązana skrzynia (informacyjne,
  do lore/komunikatów), nazwa, lore, efekt świecenia, usuwanie (wymaga [Q]).
- Wprowadzanie wartości tekstowych/liczbowych w edytorach przez czat (patrz `InputRequestService`;
  klasa `PaperNativeDialogInput` zawiera szkic pod natywne Dialogi Paper do ew. podmiany).

## Komendy

| Komenda | Opis | Uprawnienie |
|---|---|---|
| `/crates` | Otwiera menu główne (spawner -> lista skrzynek, klucz -> lista kluczy) | `dccrates.admin` |
| `/crates reload` | Przeładowuje konfigurację | `dccrates.reload` |
| `/crates create <id> <materiał>` | Tworzy nową skrzynkę | `dccrates.admin` |
| `/crates edit <id>` | Otwiera edytor skrzynki | `dccrates.admin` |
| `/crates delete <id>` | Usuwa skrzynkę | `dccrates.admin` |
| `/crates list` | Otwiera listę skrzynek bezpośrednio | `dccrates.admin` |
| `/crates key create <id> <materiał>` | Tworzy nowy klucz | `dccrates.admin` |
| `/crates key edit <id>` | Otwiera edytor klucza | `dccrates.admin` |
| `/crates key delete <id>` | Usuwa klucz | `dccrates.admin` |
| `/crates key list` | Otwiera listę kluczy bezpośrednio | `dccrates.admin` |
| `/crates key give <gracz> <id> <ilość>` | Wydaje klucz graczowi | `dccrates.give` |
| `/crates key balance <id> [gracz]` | Sprawdza liczbę posiadanych kluczy (przydatne dla wirtualnych) | brak (własne) / `dccrates.admin` (innego gracza) |
| `/crates rarity list` | Wyświetla dostępne poziomy rzadkości | brak (każdy) |

Otwieranie fizycznej skrzynki (PPM na bloku) wymaga uprawnienia `dccrates.open`.
Nazwę `/crates`, jej aliasy (domyślnie `/crate`) i aliasy podkomend ustawisz
w `command-settings.yml`.

## Uprawnienia

- `dccrates.admin` (domyślnie: op) - pełny dostęp administracyjny.
- `dccrates.open` (domyślnie: true) - otwieranie skrzynek.
- `dccrates.reload` (domyślnie: op) - przeładowanie configu.
- `dccrates.give` (domyślnie: op) - wydawanie kluczy innym graczom.
- `dccrates.crate.<id>` - dodatkowe uprawnienie specyficzne dla jednej skrzynki,
  egzekwowane tylko gdy admin włączy "Wymaganie uprawnień" dla tej skrzynki w edytorze.
  Pojedyncze węzły są dynamiczne (nadaj je przez LuckPerms), a w `paper-plugin.yml`
  zadeklarowany jest węzeł zbiorczy `dccrates.crate.*` (domyślnie: op) - dostęp do wszystkich
  takich skrzynek.

## Integracje

- **PlaceholderAPI** (opcjonalnie) - placeholdery `%...%` działają we wszystkich wiadomościach
  z `messages.yml` (dla gracza, który je dostaje) i w liniach hologramów (placeholdery
  serwerowe, odświeżane co `hologram.update-interval-ticks`). Przy starcie w konsoli pojawia
  się linia `Detected: PlaceholderAPI (<wersja>)` (ukrywana przez `logging.info: false`).

## Pliki konfiguracyjne

Każdy plik ma klucz `version` - przy starcie/reloadzie brakujące klucze są dopisywane
automatycznie z domyślnego pliku (razem z komentarzami), istniejące wartości zostają.

- `config.yml` - ustawienia ogólne, logi, animacja, hologramy, masowe otwieranie.
  - `logging.info` / `logging.debug` / `logging.warn` - poziomy logów w konsoli
    (zastąpiły dawne `log-level`, migrowane automatycznie).
  - `hologram` - wygląd hologramów (TextDisplay): `enabled`, `line-spacing`, `background`
    (`transparent`, `default` albo kolor ARGB `#80000000`), `shadow`, `see-through`, `scale`,
    `offset.x/y/z`, `facing` (`NORTH|EAST|SOUTH|WEST`), `billboard-type`
    (`FIXED|CENTER|HORIZONTAL|VERTICAL`), `alignment` (`LEFT|CENTER|RIGHT`),
    `visibility-distance` (w blokach) i `update-interval-ticks` (odświeżanie tekstu).
    Dawne `line-offset-y` i `refresh-interval-ticks` są migrowane do `offset.y`
    i `update-interval-ticks`.
- `command-settings.yml` - nazwa, opis i aliasy komendy `/crates` (wcześniej sekcja
  `command` w `config.yml`, przenoszona automatycznie) oraz dodatkowe aliasy każdej
  podkomendy (`subcommands`) i akcji `/crates key ...` (`key-subcommands`).
  Zmiana nazwy/aliasów głównej komendy wymaga restartu, aliasy podkomend działają po reloadzie.
- `messages.yml` - wszystkie komunikaty (MiniMessage, HEX, PlaceholderAPI). Każda wiadomość
  to sekcja z kanałami: `message` (czat, prefix dodawany automatycznie), `message-list`
  (kilka linii, bez auto-prefixu - użyj `<prefix>`), `actionbar`, `title`, `subtitle`,
  `time-title`, `time-subtitle` (`"0.5;2;0.5"` w sekundach). Stary zapis jako zwykły string
  nadal działa (traktowany jak `message`). Fragmenty tekstu (lore, linie hologramu, prompty
  edytora) pozostają zwykłymi stringami.
- `gui.yml` - layouty i tytuły wszystkich menu.
- `crates.yml` - definicje skrzynek i ich nagród (generowany, edytowalny też z GUI).
- `keys.yml` - definicje kluczy (generowany, edytowalny też z GUI).
- `rarities.yml` - poziomy rzadkości nagród (nazwa, kolor, świecenie) - plik startowy
  z domyślnymi wartościami, edytowalny ręcznie (obecnie brak osobnego GUI edytora).
- `data.db` - baza SQLite z lokalizacjami fizycznych bloków skrzynek.

## Budowanie

Wymagana Java 25. Projekt zawiera wrapper Gradle 9.9.1:

```
./gradlew clean build
```

Jar trafia do `build/libs/dcCrates-<wersja>.jar` (wersja w `gradle.properties`).
