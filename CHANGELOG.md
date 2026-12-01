# Changelog

Wszystkie znaczące zmiany w tym projekcie będą dokumentowane w tym pliku.

## [Unreleased]

Ukończone zadania od ostatniej wersji: 1/3

### build
- **Wersjonowanie beta**: wersja przeniesiona z `build.gradle.kts` do nowego `gradle.properties` (`version=0.1.0-b1`, `group=DcPlugins`). Jar: `build/libs/dcCrates-0.1.0-b1.jar`.
- **Gradle 9.9.1**: dodano wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper`), shadow `9.6.1`.
- **Paper `26.3.build.+`** (było `26.2.build.+`), `api-version: '26.3'` w `paper-plugin.yml`.
- **`sqlite-jdbc` `3.49.1.0`** (`compileOnly`, zgodnie z zasadami projektu).
- Usunięto nieużywane zależności `VaultAPI` i `ExcellentEconomy` (żaden kod z nich nie korzystał) oraz ich repozytoria.

### refactor
- **Klasa główna `pl.dcplugins.Main`** (była `pl.dcplugins.crates.Main`), reszta pakietów bez zmian.
- **Logi**: `log-level` w `config.yml` zastąpione sekcją `logging` (`info`/`debug`/`warn`), stara wartość migrowana automatycznie. `PluginLogger` obsługuje kolorowe linie (Adventure `Component`).
- **Komenda w `command-settings.yml`**: nazwa, opis i aliasy `/crates` przeniesione z sekcji `command` w `config.yml` (przenoszone automatycznie przy pierwszym starcie) + nowe, konfigurowalne aliasy dla każdej podkomendy i akcji `/crates key ...`.
- **`messages.yml` w formacie kanałów**: każda wysyłana wiadomość to sekcja z `message` / `message-list` / `actionbar` / `title` / `subtitle` / `time-title` / `time-subtitle`. Stary zapis stringiem nadal działa. Nowy prefiks w standardowym pomarańczowym gradiencie (`DCCRATES |`, stary domyślny jest podmieniany automatycznie), wiadomości w kolorach `#05fa11`/`#f01f1f` z interpunkcją w `<dark_gray>`.
- **Migracja configów**: `config.yml`, `messages.yml`, `gui.yml` i `command-settings.yml` dopisują brakujące klucze (z komentarzami) z domyślnych plików (`YamlUpdater`). `config.yml` i `messages.yml` mają `version: 2`.
- Zastąpiono przestarzałe `InventoryClickEvent#setCursor` przez `getView().setCursor` w edytorach skrzynki, klucza i nagrody.

### feat
- **PlaceholderAPI**: nowy `PlaceholderApiHook` (opcjonalna zależność w `paper-plugin.yml`) - placeholdery `%...%` w wiadomościach i liniach hologramów. Przy starcie logowane `Detected: PlaceholderAPI (<wersja>)`.
- **Pełne opcje hologramów (TextDisplay)** w `config.yml` -> `hologram`: `background`, `shadow`, `see-through`, `scale`, `offset.x/y/z`, `facing`, `billboard-type`, `alignment`, `visibility-distance`, `update-interval-ticks` (dawne `line-offset-y` i `refresh-interval-ticks` migrowane). Hologramy faktycznie odświeżają tekst co `update-interval-ticks` (wcześniej zadanie odświeżania było puste).
- **Uprawnienie `dccrates.crate.*`** zadeklarowane w `paper-plugin.yml` (dostęp do wszystkich skrzynek z wymogiem uprawnień).

### docs
- `docs.md`: integracje, `command-settings.yml`, format wiadomości, opcje hologramu, logi, budowanie.

### Wcześniejsze zmiany

- feat: dodano możliwość usuwania klucza - wcześniej nie było to możliwe w żaden sposób
  (ani przez GUI, ani przez komendę; `key.deleted` w messages.yml istniał od początku
  projektu, ale nigdy nie był wykorzystany). Dodano:
  - przycisk "Usuń klucz" w edytorze klucza, zabezpieczony przed przypadkowym
    usunięciem - wymaga naciśnięcia klawisza [Q] zamiast zwykłego kliknięcia,
  - komendę `/crates key delete <id>` (analogiczną do istniejącej `/crates delete <id>`
    dla skrzynek).
- fix: audyt kompletności edytorów wykrył i naprawił trzy pola modelu, które istniały
  i były używane w kodzie, ale nie miały żadnego przycisku do edycji w GUI:
  - `CrateKey#linkedCrateId` (powiązana skrzynia) - nowy przycisk w edytorze klucza,
  - `CrateReward#displayItem` (sam przedmiot nagrody) - dało się go ustawić tylko przy
    tworzeniu nowej nagrody; teraz da się go zmienić też później przez upuszczenie
    nowego przedmiotu na slot podglądu w edytorze nagrody,
  - `CrateReward#displayName` (nazwa nagrody) - analogicznie, nowy osobny przycisk
    w edytorze nagrody, niezależny od zmiany przedmiotu.
- feat: dodano klucze wirtualne (`CrateKey#isVirtual`) - klucz przechowywany jako
  licznik w nowej tabeli `virtual_keys` w bazie danych per gracz, zamiast fizycznego
  przedmiotu w ekwipunku. Zapobiega to tradowaniu/duplikacji kluczy. Rozgałęzienie
  logiki (fizyczny/wirtualny) jest w pełni ukryte wewnątrz `KeyService` - reszta
  pluginu (`CrateOpenService`, komendy, GUI) korzysta z tych samych metod
  (`countKeys`, `removeKeys`, nowe `giveKeys`) niezależnie od rodzaju klucza.
- feat: dodano `/crates key balance <id> [gracz]` - sprawdza liczbę posiadanych
  kluczy (przydatne zwłaszcza dla wirtualnych, które nie są widoczne w ekwipunku).
- feat: przebudowano edytor klucza - materiał zmienia się teraz przez upuszczenie
  przedmiotu na slot (zamiast trzymania go w ręce), PPM na tym samym slocie przełącza
  stackowanie klucza (nowe `CrateKey#isStackable`, realizowane przez
  `ItemMeta#setMaxStackSize`), dodano przycisk-przełącznik "Wirtualny".
- feat: dodano pięć kolejnych rzeczy do ustawienia w edytorze skrzynki (kolejna
  inspiracja screenshotami innego pluginu):
  - **Wymaganie uprawnień** - przycisk-przełącznik włączający dodatkowe, specyficzne
    dla danej skrzynki uprawnienie (`dccrates.crate.<id>`), egzekwowane przy interakcji
    z blokiem obok generycznego `dccrates.open`,
  - **Komendy po otwarciu** - osobna lista komend (`CrateCommandsGui`) wykonywanych
    zawsze po otwarciu tej skrzyni, niezależnie od wylosowanej nagrody (różne od
    komend przypisanych do konkretnej nagrody typu COMMAND); przy masowym otwieraniu
    wykonywane raz na całą paczkę, nie osobno dla każdej otwartej skrzyni,
  - **Limity otwierania** - opcjonalny cooldown + limit ilości otwarć w oknie czasowym,
    śledzony w pamięci per gracz/skrzynia (`OpenLimitService`); LPM włącza/wyłącza,
    SHIFT+LPM ustawia cooldown, PPM ustawia limit ilości,
  - **Przełącznik widoczności hologramu** - dodany w menu zarządzania hologramem,
    niezależny od samej treści linii - pozwala mieć zdefiniowane linie, ale tymczasowo
    ukryć hologram bez ich usuwania,
  - **Status walidacji nagród** - lore przycisku "Nagrody" w edytorze pokazuje teraz,
    czy pula nagród jest pusta (podstawowa walidacja).
- feat: dodano cztery nowe rzeczy do ustawienia w edytorze skrzynki (na podstawie
  screenshotów innego pluginu):
  - **Opis skrzyni** - osobne menu (analogiczne do hologramu) z dodawaniem/usuwaniem
    linii i czyszczeniem całości; opis to metadana skrzyni (`crates.yml` -> `description`),
  - **Przedmiot skrzyni** - upuszczenie trzymanego przedmiotu na slot ustawia go jako
    przedmiot reprezentujący skrzynię, PPM (bez trzymanego przedmiotu) przełącza
    stackowanie,
  - **Odrzucenie od bloku (knockback)** - przycisk-przełącznik; gdy włączony dla danej
    skrzynki, gracz bez uprawnień lub bez klucza (zamiast zobaczyć podgląd) zostaje
    odepchnięty od bloku - siła konfigurowalna w `config.yml`
    (`crate.knockback-horizontal-strength` / `knockback-vertical-strength`).
- feat: dodano menu główne (`/crates` bez argumentów) - spawner otwiera listę skrzynek,
  klucz (tripwire hook) otwiera nową listę kluczy (`KeyListGui`, analogiczną do listy
  skrzynek: klik na klucz otwiera jego edytor, przycisk "Dodaj nowy klucz" tworzy nowy).
  `/crates list` i nowe `/crates key list` nadal otwierają odpowiednie listy bezpośrednio,
  z pominięciem menu głównego.
- build: zmieniono wersję Paper API z `26.1.2.build.72-stable` na `26.2.build.+`
  (zawsze najnowszy dostępny build tej linii wersji).
- fix: zastąpiono przestarzałe (oznaczone do usunięcia) `Sound.valueOf(String)` nowym
  `SoundUtil.resolve()` korzystającym z `Registry.SOUNDS` w trzech miejscach
  (`CrateOpenService`, `MassOpenAnimationGui`, `ItemDisplayRouletteAnimation`).
  Zachowana pełna wsteczna kompatybilność ze starym formatem nazw dźwięków w
  config.yml (np. `ENTITY_PLAYER_LEVELUP`) - konwertowane automatycznie na klucz
  rejestru (np. `entity.player.levelup`).
- build: zmieniono numer wersji pluginu z `1.0-beta1` na `0.1.0`.
- build: podniesiono wersję Paper API z `1.21.11-R0.1-SNAPSHOT` na `26.1.2.build.72-stable`.
- build: `sqlite-jdbc` przeniesiony z `implementation` na `compileOnly` - sterownik
  SQLite jest już dostarczany przez sam serwer Paper w runtime, więc nie ma potrzeby
  pakować go do własnego jara (usunięto też związaną z tym relokację w shadowJar).
- build: podniesiono wymaganą wersję Javy do 25 (toolchain + bytecode release) -
  wymagane przez integrację z ExcellentEconomy.
- fix: odpięcie bloku od skrzynki (przycisk "Odepnij blok" w edytorze) nie zawsze
  usuwało fizyczny hologram (encje TextDisplay) znad bloku. `HologramManager#remove`
  dodatkowo skanuje i usuwa teraz wszelkie encje TextDisplay fizycznie znajdujące się
  w okolicy bloku, niezależnie od stanu wewnętrznej mapy referencji.
- feat: dodano typy nagród - ITEM (daje przedmiot, jak dotychczas) oraz COMMAND
  (wykonuje z konsoli dowolną listę komend, z placeholderem %player%). Przełącznik
  typu i lista komend (dodawanie/usuwanie) dostępne w nowym, pełnym edytorze
  pojedynczej nagrody (RewardEditGui), otwieranym po kliknięciu w nagrodę na liście.
- feat: dodano system "Rarity Weights" (https://nightexpressdev.com/excellentcrates/rewards/rarity-weights/) -
  opcjonalny dwuetapowy system losowania: najpierw rzadkość proporcjonalnie do jej wagi
  (nowe pole `weight` w rarities.yml), spośród rzadkości reprezentowanych w puli danej
  skrzynki, a dopiero potem konkretna nagroda w obrębie tej rzadkości wg jej szansy.
  Włączany globalnie (`config.yml` -> `rewards.rarity-weights-enabled`, domyślnie
  wyłączone) lub nadpisywany per-skrzynka nowym przyciskiem-przełącznikiem w edytorze.
- refactor: losowanie finałowych nagród przeniesione z animacji (`CrateOpenAnimation`,
  `ItemDisplayRouletteAnimation`, `MassOpenAnimationGui`) do `CrateOpenService` -
  animacje teraz tylko wizualizują już wylosowaną nagrodę, co pozwoliło scentralizować
  logikę wyboru między losowaniem zwykłym a Rarity Weights w jednym miejscu.
- refactor: pełny edytor pojedynczej nagrody (RewardEditGui) zastępuje poprzednie
  skróty klawiszowe (LPM/PPM/SHIFT+LPM) w liście nagród - teraz każdy klik na nagrodę
  otwiera menu z podglądem, typem, szansą, rzadkością, komendami i usuwaniem.
- feat: dodano system rzadkości nagród - konfigurowalne poziomy (np. Common, Uncommon,
  Rare, Epic, Legendary) w nowym pliku `rarities.yml` (nazwa MiniMessage + efekt
  świecenia dla każdego poziomu). Przypisywane per-nagroda w menu "Nagrody"
  (SHIFT + LPM otwiera wybór rzadkości), automatycznie widoczne jako dodatkowa linia
  lore i efekt glow wszędzie tam, gdzie nagroda się pokazuje - podgląd skrzynki, lista
  nagród w edytorze, animacja GUI oraz animacja WORLD (ItemDisplay). Faktycznie wydany
  graczowi przedmiot pozostaje czysty (bez dopisanego lore) - rzadkość to wyłącznie
  element prezentacji w GUI/animacjach.
- feat: dodano `/crates rarity list` - wypisuje wszystkie zdefiniowane rzadkości.
- feat: dodano trzy nowe rzeczy do ustawienia w edytorze skrzynki:
  - osobne menu zarządzania liniami hologramu (`HologramLinesGui`) - dodawanie, usuwanie
    pojedynczych linii (PPM) i czyszczenie wszystkich naraz (powrót do domyślnej treści);
    każda zmiana od razu odświeża fizyczne hologramy nad blokami tej skrzynki,
  - zmiana materiału bloku (ikony skrzynki) z trzymanego przedmiotu,
  - przycisk "Podgląd skrzynki" otwierający GUI dokładnie takie, jakie widzi gracz.
- feat: dodano osobne menu zarządzania listą nagród skrzynki (`RewardListGui`, przycisk
  "Nagrody" w edytorze skrzynki) - pozwala dodawać nowe nagrody (z trzymanego przedmiotu),
  zmieniać szansę (LPM) oraz usuwać (PPM) istniejące, bez konieczności ponownego
  wpisywania komendy. Lista odświeża się natychmiast po każdej zmianie.
- fix: animacja WORLD (ItemDisplay) jest teraz poprawnie wyśrodkowana nad blokiem
  skrzynki - wcześniej była przesunięta o pół bloku, bo lokalizacja bloku wskazuje
  na jego narożnik, a nie środek.
- feat: rozmiar GUI animacji masowego otwierania dopasowuje się teraz automatycznie
  do liczby otwieranych skrzyń (jeden rząd na otwarcie + rząd znacznika), zamiast
  zawsze pokazywać pełne 6 rzędów niezależnie od ilości.
- feat: dodano `animation.world.forward-offset` i `animation.world.side-offset`
  w config.yml - pozwalają przesunąć całą ruletkę WORLD do przodu/tyłu i w bok
  względem bloku skrzynki, niezależnie od wysokości i szerokości rozstawu.
- fix: `mass-open.max-amount` jest teraz zawsze ograniczane do twardego limitu 5
  (fizyczne ograniczenie rozmiaru GUI w Minecrafcie), żeby błędna wartość w configu
  nie powodowała próby zapisu poza rozmiar inventory.
- feat: blok powiązany ze skrzynką jest teraz zawsze chroniony przed zniszczeniem
  (niezależnie od uprawnień gracza) - zapobiega przypadkowej utracie skrzynki.
- feat: dodano przycisk "Odepnij blok" w edytorze skrzynki (`/crates edit <id>`),
  pozwalający zdjąć powiązanie wskazywanego bloku bez konieczności jego niszczenia.
- fix: hologram jest teraz od razu tworzony/usuwany po powiązaniu/odpięciu bloku
  (wcześniej wymagało to `/crates reload`).
- fix: usunięcie skrzynki (`/crates delete` lub przycisk w edytorze) sprząta teraz
  wszystkie powiązane z nią fizyczne lokalizacje bloków i ich hologramy, zamiast
  zostawiać osierocone wpisy w bazie danych.
- fix: naprawiono tabulację podkomend `/crates` - Tab naciśnięty od razu po spacji
  (bez wpisanej litery) teraz poprawnie pokazuje podpowiedzi na każdym poziomie
  zagnieżdżenia (`key create/edit/give`, ID skrzynek/kluczy, nazwy graczy).
- fix: naprawiono podstawianie `<prefix>` w messages.yml - tag nie był traktowany
  jako placeholder przez MiniMessage i wyświetlał się dosłownie w wiadomościach.
- refactor: usunięto wszystkie zahardkodowane w kodzie Javy teksty, materiały, dźwięki
  (głośność/pitch) i parametry cząsteczek - wszystko przeniesione do config.yml, gui.yml
  i messages.yml (poza jedynym wyjątkiem: `Material.AIR` używanym do sprawdzania pustej ręki).
  Dotyczy m.in. edytora skrzynki, edytora klucza, listy skrzynek, komunikatów komend,
  promptów wprowadzania wartości, domyślnych linii hologramu oraz parametrów obu animacji.
- refactor: w animacji WORLD zastąpiono parametr `spacing` (stały odstęp między encjami)
  parametrem `max-width` (zasięg animacji w lewo/prawo od skrzynki w blokach, domyślnie 1.0).
  Odstęp między encjami jest teraz wyliczany automatycznie tak, aby skrajne przedmioty
  nigdy nie wykraczały poza zadany zasięg - niezależnie od `item-count`.
- feat: dodano drugi tryb animacji otwierania - WORLD: fizyczna ruletka z encji
  `ItemDisplay` unoszących się nad blokiem skrzynki. Rząd itemów przełącza się coraz
  wolniej (kwadratowe zwalnianie), a finałowa nagroda płynnie powiększa się (scale)
  z towarzyszącymi cząsteczkami i dźwiękiem po zatrzymaniu.
- feat: tryb animacji (`GUI` / `WORLD`) wybierany globalnie w `config.yml`
  (`animation.type`) lub nadpisywany per-skrzynka w edytorze GUI (przycisk-przełącznik
  z kompasem: domyślny -> GUI -> WORLD -> domyślny).
- feat: nowa sekcja `animation.world` w `config.yml` - liczba itemów w rzędzie, odstępy,
  wysokość, tempo zwalniania, docelowa skala, cząsteczka i jej ilość, opóźnienie znikania.
- feat: dodano opcjonalny ekran potwierdzenia ("Potwierdź otwarcie x<n>") między wyborem
  ilości a animacją masowego otwierania - klucze są pobierane dopiero po potwierdzeniu.
  Włączany/wyłączany przez `config.yml` -> `mass-open.confirm-enabled` (domyślnie: true).
- feat: przeprojektowano masowe otwieranie skrzynek - ekran wyboru ilości ("Ile skrzynek
  otworzyć?") uruchamia od razu otwieranie po kliknięciu, a następnie ekran animacji
  ("Otwieranie x<n>: <nazwa>") z osobnym rzędem ruletki dla każdego otwarcia (max 5 naraz),
  zatrzymujących się jednocześnie w tej samej kolumnie oznaczonej zieloną szybą-znacznikiem.
- refactor: `CrateOpenService#openMass` zastąpiono dwuetapowym `tryConsumeKeysForMass` +
  `finishMassOpen`, aby nagrody były wydawane dopiero po zakończeniu animacji w GUI.
- build: `mass-open.max-amount` w config.yml domyślnie ustawiony na 5 (liczba rzędów w GUI).

## 1.0-beta1

- feat: pierwsza wersja pluginu dcCrates - system skrzynek z kluczami.
- feat: GUI podglądu skrzynki z trzema trybami otwarcia (animacja / natychmiast / masowo).
- feat: animacja otwierania w stylu ruletki oparta o BukkitRunnable.
- feat: masowe otwieranie skrzynek z wyborem ilości w GUI.
- feat: hologramy nad skrzynkami zbudowane z encji TextDisplay.
- feat: edytor GUI skrzynek (nazwa, klucz, hologram, nagrody, animacja, bindowanie bloku).
- feat: edytor GUI kluczy (materiał, nazwa, lore, świecenie).
- feat: wprowadzanie wartości w edytorach przez czat (InputRequestService) + szkic natywnych
  Dialogów Paper do opcjonalnej podmiany (PaperNativeDialogInput).
- feat: przechowywanie definicji skrzynek/kluczy w crates.yml / keys.yml.
- feat: przechowywanie lokalizacji fizycznych bloków skrzynek w SQLite.
- feat: rejestracja komend przez nowoczesne Brigadier Command API Papera (paper-plugin.yml).
- build: konfiguracja Gradle (Shadow, Paper API 1.21.11, sqlite-jdbc 3.53.2.0).
