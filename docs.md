# dcCrates

System skrzynek (crate) dla Paper 26.3 z kluczami, animacją otwierania w stylu ruletki,
masowym otwieraniem, hologramami (TextDisplay) oraz w pełni graficznym edytorem w GUI.

## Funkcje

- Fizyczne bloki skrzynek (dowolny materiał) bindowane do lokalizacji w świecie (SQLite).
- **Szybkie otwieranie (SHIFT + PPM na bloku skrzynki)** - bez podglądu i animacji otwiera
  skrzynkę za wszystkie posiadane klucze (najwyżej `quick-open.max-amount`, `0` = bez limitu),
  a na czacie wypisuje nagłówek (`crate.quick-open-summary`) i po linii na każdą wylosowaną
  nagrodę z liczbą trafień, od najczęstszej (`crate.quick-open-reward`). Komendy po otwarciu
  wykonują się raz na całą paczkę. Włącznik `quick-open.enabled` w `config.yml`, uprawnienie
  `dccrates.quickopen`. Przedmioty, które nie mieszczą się w ekwipunku, lądują na ziemi pod
  graczem (dotyczy każdego sposobu otwierania).
- **Blokada pełnego ekwipunku** - gracz z mniej niż `crate.min-free-slots` (domyślnie 1) wolnymi
  slotami w ekwipunku nie otworzy skrzynki w żaden sposób (zwykle, masowo, SHIFT + PPM,
  "Otwórz ponownie"): dostaje komunikat `crate.inventory-full`, a klucz zostaje. `0` wyłącza
  sprawdzanie.
- **Modele ModelEngine na skrzynkach** (wymaga pluginu ModelEngine) - w edytorze skrzynki
  przycisk „Model ModelEngine” (`slot-model` w `menus/crate-editor.yml`): klik otwiera listę
  wczytanych modeli ModelEngine (menu `menus/model-select.yml`, papier z ID modelu, strony),
  kliknięcie modelu go ustawia; SHIFT + klik obraca model o
  `modelengine.yaw-step` stopni, prawy klik usuwa model. Model stoi na każdym powiązanym bloku
  skrzynki (na encji-atrapie, bez prawdziwej encji w świecie), gra w kółko animację
  bezczynności, a przy otwarciu przez gracza z kluczem - raz animację otwarcia (z podglądu:
  animacja, bez animacji, masowo, oraz SHIFT + PPM).
  Klik w hitbox modelu działa jak klik w blok (`modelengine.click-opens`). Modele odświeżają się
  same po `/meg reload` i `/crates reload`; w `crates/<id>.yml` zapisane jako `model-id` i `model-yaw`.
- **Modele Nexo na skrzynkach** (wymaga pluginu Nexo) - w edytorze skrzynki przycisk „Model Nexo”
  (`slot-nexo-model` w `menus/crate-editor.yml`, domyślnie slot 34): klik otwiera listę przedmiotów
  Nexo z ich teksturami (`menus/model-select.yml`, z wyszukiwarką), kliknięcie przedmiotu go ustawia,
  SHIFT + klik obraca model o `nexo-model.yaw-step` stopni, prawy klik usuwa model. Przedmiot (także
  mebel Nexo) stoi na każdym powiązanym bloku skrzynki jako encja ItemDisplay (niezapisywana w świecie,
  stawiana w załadowanych chunkach co `nexo-model.check-interval-ticks`, także gdy Nexo wczyta
  przedmioty po starcie). Żeby ukryć sam blok, ustaw skrzynce materiał bloku `BARRIER` - klik w blok
  dalej otwiera skrzynkę. W `crates/<id>.yml` zapisane jako `nexo-model-id` i `nexo-model-yaw`.
  Skrót: kliknięcie przedmiotu Nexo, który nie jest blokiem (np. mebla), przy wyborze „Materiał
  bloku” ustawia go jako model Nexo skrzynki, a materiał bloku zmienia na `nexo-model.hidden-block`
  (domyślnie `BARRIER`). Skrzynia z modelem Nexo ma w liście skrzynek i przy wyborze skrzyni w
  edytorze klucza ikonę przedmiotu Nexo zamiast materiału bloku.
- **Animacje modelu per skrzynka** - SHIFT + PPM na modelu w liście modeli otwiera listę jego
  animacji (menu `menus/animation-select.yml`). Klik ustawia animację bezczynności, prawy klik -
  animację otwarcia (wybiera też ten model, jeśli był inny); SHIFT + LPM na animacji używanej
  przez skrzynkę wyłącza ją dla tej skrzynki (bezczynność i/lub otwarcie), także gdy pochodzi
  z `modelengine.idle-animation` / `open-animation` w `config.yml`. Animacje
  używane przez skrzynkę świecą i mają opis „Używana jako”. Zapis w `crates/<id>.yml` jako
  `model-idle-animation` i `model-open-animation` (brak klucza = z `config.yml`, `''` = bez
  animacji). Zmiana albo usunięcie
  modelu kasuje animacje wybrane dla poprzedniego. Przycisk modelu w edytorze pokazuje obie
  animacje (`<idle>`, `<open>` w `slot-model-lore`).
- **Klucze z wyglądem przedmiotów Nexo** (wymaga pluginu Nexo) - w `keys.yml`
  `material: nexo:<id>` (np. `material: nexo:golden_key`) albo w edytorze klucza przycisk
  „Model klucza” (`slot-model` w `menus/key-editor.yml`): klik otwiera listę przedmiotów Nexo
  (menu `menus/model-select.yml`, każdy pokazany jako prawdziwy przedmiot Nexo z teksturą -
  `entry-use-model-item`), kliknięcie wybiera model, prawy klik go usuwa. Upuszczenie
  przedmiotu Nexo na „Przedmiot klucza” też ustawia `nexo:<id>`. Klucz dostaje materiał
  i wszystkie komponenty przedmiotu Nexo (model, tekstura...) bez danych Nexo, więc Nexo nie
  traktuje go jak swojego przedmiotu; nazwa, lore i świecenie są z klucza. Bez Nexo (albo przy
  nieznanym id) klucz ma materiał zapasowy (materiał przedmiotu Nexo z chwili wyboru,
  z `keys.yml` - `TRIPWIRE_HOOK`).
- Podgląd skrzynki w GUI ("Skrzynka <Nazwa>") z pulą nagród i trzema osobnymi przyciskami
  otwarcia (każdy na zwykłe kliknięcie; slot, przedmiot, nazwa i opis każdego w
  `menus/preview.yml`: `open-animation-*`, `open-instant-*`, `open-mass-*`):
  - **Otwórz z animacją** - otwarcie z animacją. Tryb animacji wybierany globalnie w `config.yml`
    (`animation.type: GUI`, `WORLD` lub `ROLL`) lub nadpisywany per-skrzynka w edytorze:
    - `GUI` - ruletka w osobnym menu `menus/opening.yml` (podgląd zamyka się po pobraniu klucza):
      przewijające się itemy w `roulette-slots`, zatrzymują się na `final-slot`; dalej `title`,
      `size`, `filler-material`, `marker-material` i `marker-slots` (znaczniki slotu wygranej).
      Kliknięcia w tym menu nic nie robią, więc w trakcie animacji nie da się otworzyć skrzynki
      drugi raz. Przy `lock-while-rolling: true` (domyślnie; to samo w `menus/mass-open-animation.yml`)
      menu nie da się zamknąć, dopóki ruletka się kręci - Escape / E otwiera je z powrotem. Po
      wylosowaniu menu zamyka się samo po `close-delay-ticks` (domyślnie 40 = 2 s, `0` = zostaje
      otwarte; to samo w `menus/mass-open-animation.yml`). Migracja `config.yml` do wersji 5 przenosi stare `animation.roulette-slots`
      i `animation.final-slot` do tego menu,
    - `WORLD` - fizyczna ruletka z encji `ItemDisplay` unoszących się nad blokiem skrzynki:
      taśma przedmiotów płynnie przesuwa się w bok i łagodnie zwalnia (ease-out), przedmioty
      wjeżdżają i zjeżdżają na krawędziach przez zmianę skali, przy każdym mijającym środek gra
      klik (`animation.sound-tick`), a finałowa nagroda płynnie powiększa się (scale)
      z towarzyszącymi cząsteczkami i dźwiękiem. Ustawienia w `animation.world`: `item-count`,
      `max-width`, `steps` (o ile przedmiotów przesuwa się taśma), `duration-ticks` (czas),
      `frame-ticks` (co ile ticków ruch, 1 = najpłynniej), `smoothing-ticks` (zapas wygładzania
      ruchu chroniący przed drganiami, domyślnie 2), `glow` / `glow-color` (poświata wokół
      wylosowanej nagrody, włącz / wyłącz i kolor `#RRGGBB`), `particles` (cząsteczki przy
      wygranej, włącz / wyłącz) i dalsze opcje wyglądu,
    - `ROLL` - okno dialogowe (wymaga paczki zasobów pluginu, patrz niżej): pasek slotów z tłem
      w kolorze rzadkości przewija się i zwalnia pod grubszą, pustą w środku ramką-wskaźnikiem,
      a nad paskiem widać nazwę nagrody pod wskaźnikiem. Przycisk **Pomiń** (i Escape) od razu
      pokazuje wynik. Potem drugie okno: wygrana powiększona w ramce (z liczbą sztuk), jej nazwa,
      ile kluczy zostało i przyciski **Otwórz ponownie** (odbiera i od razu otwiera kolejną
      skrzynkę; znika, gdy nie ma kluczy) oraz pod nim **Odbierz** (odbiera i zamyka okno, tak samo
      Escape).
      Masowe otwieranie w trybie ROLL: tytuł `<skrzynka> x<n>`, jeden rząd paska na skrzynkę
      z nazwą nagrody pod wskaźnikiem nad każdym rzędem (`mass-reward-names` w `menus/roll.yml`),
      a w wyniku ramki obok siebie z nazwami pod spodem ("Otwórz ponownie" otwiera tyle samo,
      ile się da). Nagrody są wylosowane i klucze pobrane przed startem, a wydawane dopiero przy
      odbiorze - nieodebrane trafiają do gracza same po `animation.roll.claim-timeout-seconds`,
      przy wyjściu z serwera i przy wyłączeniu pluginu.
  - **Otwórz bez animacji** - otwarcie natychmiastowe,
  - **Otwórz masowo** - masowe otwieranie: najpierw wybór ilości ("Ile skrzynek otworzyć?"), następnie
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
  potem konkretna nagroda w obrębie tej rzadkości (wg jej wagi). Szansa nagrody to wtedy
  `waga rzadkości / suma wag rzadkości × waga nagrody / suma wag nagród tej rzadkości`.
  Domyślnie wyłączone - bez tego system losuje bezpośrednio wg wagi każdej nagrody.
- **System wag nagród** (jak w ExcellentCrates) - każda nagroda ma **wagę** (`weight`
  w `crates/<id>.yml`, ustawianą w edytorze nagrody). Szansa na wylosowanie to
  `waga nagrody / suma wag nagród skrzynki × 100%`, więc wagi nie muszą sumować się do 100:
  nagroda z wagą 10 wypada dwa razy częściej niż ta z wagą 5. Waga `0` = nagroda nigdy
  nie wypada (dalej widać ją w podglądzie, z szansą 0%); waga ujemna jest zapisywana jako 0.
  Skrzynka bez żadnej nagrody z wagą > 0 nie otwiera się (komunikat `crate.no-rewards`, klucz
  nie jest zabierany). Lore nagrody w podglądzie i animacjach pokazuje realną szansę
  (`item.reward-lore-chance`, `<chance>`), a w edytorze dodatkowo wagę i sumę wag
  (`item.reward-lore-weight`, `<weight>`, `<total-weight>`). Liczby idą przez `number-formatting`.
  Stary klucz `chance` w plikach skrzynek jest czytany jako waga i przy zapisie zamieniany na `weight`.
- **Typy nagród** - każda nagroda może być typu `ITEM` (daje przedmiot, jak dotychczas)
  lub `COMMAND` (wykonuje z konsoli dowolną listę komend, z placeholderem `%player%`,
  np. `eco give %player% 1000`). Ikona nagrody (displayItem) służy zawsze do prezentacji
  w GUI/animacjach, niezależnie od typu.
- Edytor GUI dla adminów: nazwa, klucz (wybierany z listy kluczy, `menus/key-select.yml`), hologram (osobne menu: dodawanie, usuwanie
  pojedynczych linii, czyszczenie wszystkich, przełącznik widoczności), pozycja hologramu
  (przycisk `slot-hologram-offset`, domyślnie slot 32: klik - wysokość Y, SHIFT + klik - X,
  prawy klik - Z, SHIFT + prawy klik - powrót do `hologram.offset` z `config.yml`; pierwsza
  zmiana bierze pozostałe osie z `config.yml`; zapis w `crates/<id>.yml` jako `hologram-offset.x/y/z`), opis skrzyni
  (osobne menu, analogiczne do hologramu), nagrody (osobna lista ze statusem walidacji;
  nową nagrodę dodajesz kliknięciem przedmiotu we własnym ekwipunku, na dole okna listy,
  i podaniem wagi + pełny edytor pojedynczej nagrody: przedmiot [upuść na podgląd, aby zmienić], nazwa,
  typ ITEM/COMMAND (wybór w oknie dialogowym), waga (przycisk `slot-weight`: waga / suma wag i realna szansa), rzadkość, lista komend, flagi przedmiotu [osobne menu
  `menus/item-flags.yml`: przełączniki `HIDE_ENCHANTS`, `HIDE_ATTRIBUTES` itd. z opisem, co robi
  każda flaga (`flag-descriptions`), zapisywane
  na przedmiocie nagrody, więc działają też na przedmiocie, który dostaje gracz], usuwanie), czas animacji, tryb
  animacji (wybór w oknie dialogowym: GUI / WORLD / ROLL; skrzynia bez własnego trybu używa
  `animation.type` z `config.yml` i ten tryb jest podświetlony), wagi rzadkości (wybór
  w oknie dialogowym: domyślne / włączone / wyłączone), materiał
  bloku (kliknij przycisk, potem blok we własnym ekwipunku; przedmioty, które nie są
  blokami, są odrzucane), przedmiot skrzyni (upuść przedmiot na slot, aby ustawić + przełącznik
  stackowania), odrzucenie od bloku (knockback, przycisk-przełącznik), wymaganie
  dodatkowego uprawnienia per-skrzynka (`dccrates.crate.<id>`), komendy wykonywane
  zawsze po otwarciu (niezależnie od nagrody), limity otwierania (cooldown + ilość
  w oknie czasowym), podgląd skrzynki, bindowanie/odpięcie bloku.
- Edytor GUI kluczy: przedmiot (upuść, aby zmienić + PPM przełącza stackowanie), model z Nexo
  (lista do wyboru, PPM usuwa),
  przełącznik "wirtualny" (klucz jako licznik w bazie danych zamiast fizycznego
  przedmiotu - nie da się go zgubić ani stradować), powiązana skrzynia (informacyjne,
  do lore/komunikatów; wybierana z listy skrzyń `menus/crate-select.yml`, PPM czyści), nazwa
  (klik - własna, PPM - szablon), lore (klik dodaje linię - pierwsza zastępuje szablon, PPM -
  szablon, SHIFT + PPM usuwa ostatnią linię; przy lore z szablonu klucz dostaje własne lore:
  szablon bez ostatniej linii), efekt świecenia, usuwanie (wymaga [Q]). Przyciski nazwy i lore pokazują źródło
  (`<source>`: własne / szablon).
- **Efekty skrzyni** - przycisk „Efekty skrzyni” w edytorze skrzynki (`slot-effects`, domyślnie
  slot 33) otwiera menu `menus/crate-effects.yml`:
  - **Cząsteczki** wokół bloku: włącznik, kształt (`RING`, `HELIX`, `SPIRAL`, `SPHERE`, `PULSAR`,
    `BEACON`, `VORTEX`, `CUBE`) i cząsteczka (z listy `effects.particles.types`). Kliknięcie otwiera
    okno dialogowe z przyciskiem każdej opcji; aktualna jest wyróżniona (skrzynia bez własnej
    wartości ma wyróżnioną tę z `config.yml`).
  - **Krążące nagrody** - losowe nagrody skrzynki (encje `ItemDisplay`) krążą nad blokiem, lekko się
    unoszą i co `swap-seconds` po kolei płynnie maleją i zmieniają się na inne. Włącznik i liczba
    nagród (klik - suwak w oknie dialogowym od 1 do `max-count`, SHIFT + prawy - z `config.yml`). Na czas
    animacji WORLD nad blokiem krążące nagrody znikają i wracają po jej końcu.
  - Ustawienia ogólne w sekcji `effects` w `config.yml`. Efekty działają tylko, gdy gracz jest bliżej
    niż `effects.player-distance`; encje nagród nie zapisują się w świecie i odtwarzają się same po
    załadowaniu chunka. Zapis w `crates/<id>.yml`: `effects.particles`, `particle`, `shape`, `rewards`,
    `rewards-count` (brak `particle` / `shape`, `rewards-count: -1` = z `config.yml`).
- **Szablon wyglądu kluczy** - `key-template.name` i `key-template.lore` w `config.yml`
  (placeholdery `<key_id>`, `<crate_name>` - nazwa powiązanej skrzyni, bez niej ID klucza).
  Używa go każdy klucz bez własnej nazwy / lore (w `keys.yml` brak `display-name` / `lore`),
  także nowo tworzone klucze. Zmiana szablonu + `/crates reload` zmienia wygląd wszystkich
  takich kluczy (nowo wydanych). Migracja `keys.yml` do wersji 2 przełącza na szablon klucze
  z nieedytowaną nazwą (równą ID) i pustym lore.
- Wszystkie wartości w edytorach podaje się wyłącznie w natywnych oknach dialogowych (nie na czacie
  i bez przeklikiwania przycisku): tekst i liczby - pole tekstowe z przyciskami „Zapisz” / „Anuluj”
  (opis pytania: `editor.prompt-*` / `editor.set-*-title`); opcje z listy (kształt i cząsteczka
  efektu, tryb animacji, wagi rzadkości, typ nagrody) - przycisk każdej opcji, kliknięcie od razu
  wybiera (`input.choice-option` / `input.choice-current`), a po najechaniu na przycisk widać opis,
  co dana opcja robi (sekcja `choice-info` w `messages.yml`, pusty tekst = brak opisu); liczba krążących nagród - suwak. Po zapisie menu edytora otwiera się ponownie z nową wartością, a „Anuluj”
  albo Esc wraca do menu, z którego padło pytanie. Przy złej liczbie okno otwiera się ponownie
  z wpisanym tekstem. Teksty okien: sekcja `input` w `messages.yml`; szerokość pola, limit znaków,
  układ przycisków wyboru i czas ważności przycisków: sekcja `input-dialog` w `config.yml`
  (patrz `InputRequestService`). Komenda `/crates cancelinput` została usunięta.

- **Limity wygranych nagród** (edytor nagrody) - globalny (cały serwer) i na gracza, w bazie.
  Wyczerpana nagroda nie wypada; zamiast niej może wypaść **nagroda zastępcza** (inna nagroda
  tej skrzynki). SHIFT + PPM na przycisku limitu zeruje liczniki. Pomija: `dccrates.bypass.limit`.
- **Cooldowny nagród i skrzynek** - globalne i gracza, `codziennie` (reset o
  `cooldowns.daily-reset-time`, strefa `cooldowns.timezone`) albo własny czas w sekundach.
  Cooldown skrzynki ustawia przycisk "Cooldown skrzynki" w edytorze (LPM globalny, PPM gracza).
  Pomija: `dccrates.bypass.cooldown`. Czas w wiadomościach jako `1h 5m 3s` (`messages.yml: time.*`).
- **Ogłoszenia wygranych** (per nagroda) - wiadomość `reward.broadcast` do wszystkich graczy.
- **Opis nagrody** - linie pod nazwą w podglądzie, niezależne od lore przedmiotu. Lore podglądu
  pokazuje też pozostałe wygrane, cooldown, niedostępność i nagrodę zastępczą.
- **Sortowanie nagród** (lista nagród w edytorze) - po wadze, rzadkości, nazwie albo ID, na stałe.
- **Strony podglądu** - nagrody ponad `reward-slots` trafiają na kolejne strony.
- **Anty-spam kliknięć** w blok skrzynki (`crate.interact-cooldown-ms`).
- **Historia otwarć** (`history.*`) - plik `history.log` i/lub konsola: data, gracz, skrzynka, nagroda.
- **Nieodebrane klucze** - klucze dla gracza offline albo bez miejsca czekają w bazie; wydawane
  po wejściu (`keys.auto-redeem-on-join`, opóźnienie `keys.redeem-delay-ticks`) albo przez
  `/crates key redeem`.
- **Edytor rzadkości** - przycisk "Rzadkości" w menu głównym: lista, dodawanie (ID), nazwa, waga,
  kolor (ROLL), poświata, usuwanie. Zapis od razu do `rarities.yml`.
- **Nazwy w animacji WORLD** - nad każdym przedmiotem taśmy TextDisplay z nazwą nagrody
  (`animation.world.names`, tekst `animation.world-name`); nazwa podąża za przedmiotem
  i powiększa się razem z wygraną.
- **Bloki i meble Nexo jako skrzynki** - `/crates assign` albo "Powiąż blok" na meblu / bloku Nexo;
  klik otwiera skrzynkę, zniszczenie jest blokowane.

## Placeholdery

Działają z PlaceholderAPI (`%dccrates_...%`), a bez niego są podstawiane wewnętrznie w wiadomościach
i hologramach. Nagrodę podaje się jako `<skrzynia>;<id_nagrody>`.

| Placeholder | Wartość |
|---|---|
| `%dccrates_keys_<klucz>%` | Klucze gracza (wirtualne albo w ekwipunku) |
| `%dccrates_unclaimed_<klucz>%` | Nieodebrane klucze gracza |
| `%dccrates_crate_cooldown_<skrzynia>%` | Pozostały cooldown skrzynki gracza |
| `%dccrates_crate_global_cooldown_<skrzynia>%` | Pozostały globalny cooldown skrzynki |
| `%dccrates_crate_total_weight_<skrzynia>%` | Suma wag nagród |
| `%dccrates_crate_rewards_<skrzynia>%` | Liczba nagród |
| `%dccrates_reward_chance_<skrzynia>;<nagroda>%` | Szansa nagrody w % |
| `%dccrates_reward_weight_<skrzynia>;<nagroda>%` | Waga nagrody |
| `%dccrates_reward_limit_global_<skrzynia>;<nagroda>%` | Pozostałe wygrane na serwerze (`-1` = bez limitu) |
| `%dccrates_reward_limit_player_<skrzynia>;<nagroda>%` | Pozostałe wygrane gracza (`-1` = bez limitu) |
| `%dccrates_reward_cooldown_<skrzynia>;<nagroda>%` | Pozostały cooldown nagrody dla gracza |

## API dla innych pluginów

`Bukkit.getServicesManager().load(pl.dcplugins.crates.api.DcCratesApi.class)` - skrzynki
(`getCrates`, `getCrate`, `getCrateAt`), klucze (`getKeys`, `giveKeys` - offline trafiają do
nieodebranych, `takeKeys`), `roll` (losowanie bez wydawania) i `openCrate` (darmowe otwarcie).
Zdarzenia: `api.event.CrateOpenEvent` (przed otwarciem, anulowalne; skrzynka, ilość, czy darmowe)
i `api.event.RewardWinEvent` (po wydaniu nagrody).

## Komendy

| Komenda | Opis | Uprawnienie |
|---|---|---|
| `/crates` | Otwiera menu główne (spawner -> lista skrzynek, klucz -> lista kluczy) | `dccrates.admin` |
| `/crates reload` | Przeładowuje konfigurację | `dccrates.reload` |
| `/crates create <id> <materiał>` | Tworzy nową skrzynkę | `dccrates.admin` |
| `/crates edit <id>` | Otwiera edytor skrzynki | `dccrates.admin` |
| `/crates delete <id>` | Usuwa skrzynkę | `dccrates.admin` |
| `/crates list` | Otwiera listę skrzynek bezpośrednio | `dccrates.admin` |
| `/crates key create <id> <materiał>` | Tworzy nowy klucz (materiał albo `nexo:<id>`, podpowiadane z Nexo) | `dccrates.admin` |
| `/crates key edit <id>` | Otwiera edytor klucza | `dccrates.admin` |
| `/crates key delete <id>` | Usuwa klucz | `dccrates.admin` |
| `/crates key list` | Otwiera listę kluczy bezpośrednio | `dccrates.admin` |
| `/crates key give <gracz> <id> <ilość>` | Wydaje klucz graczowi; offline albo bez miejsca - do nieodebranych | `dccrates.give` |
| `/crates key remove <gracz> <id> <ilość>` | Zabiera klucze (także offline: wirtualne i nieodebrane) | `dccrates.take` |
| `/crates key redeem` | Odbiera nieodebrane klucze | `dccrates.redeem` |
| `/crates open <skrzynia> [gracz]` | Otwiera skrzynkę bez klucza (z animacją skrzynki) | `dccrates.command.open` |
| `/crates preview <skrzynia> [gracz]` | Podgląd nagród skrzynki | `dccrates.preview` / `dccrates.preview.others` |
| `/crates assign <skrzynia>` | Przypisuje wskazany blok lub mebel Nexo do skrzynki | `dccrates.admin` |
| `/crates keyall <skrzynia> <ilość>` (alias `giveall`) | Daje klucz powiązany ze skrzynią każdemu graczowi online (zamiast skrzyni można podać ID klucza). Gracze dostają wiadomość i tytuł (`key.keyall-received`), wydający podsumowanie z liczbą graczy | `dccrates.give` |
| `/crates key balance <id> [gracz]` | Sprawdza liczbę posiadanych kluczy (przydatne dla wirtualnych) | brak (własne) / `dccrates.admin` (innego gracza) |
| `/crates rarity list` | Wyświetla dostępne poziomy rzadkości | brak (każdy) |
| `/crates pack` | Buduje paczkę zasobów animacji ROLL w tle (i kopiuje ją, gdy włączone `clone-on-build`); po `/crates reload` paczka też powstaje w tle. Przy starcie serwera paczka budowana jest od razu, przed Nexo (Nexo ładuje się po dcCrates), żeby gracze nie dostali starej wersji. Po przebudowaniu w trakcie gry przeładuj paczkę w Nexo | `dccrates.pack` |

Otwieranie fizycznej skrzynki (PPM na bloku) wymaga uprawnienia `dccrates.open`;
SHIFT + PPM (otwarcie za wszystkie klucze) dodatkowo `dccrates.quickopen`.
Nazwę `/crates`, jej aliasy (domyślnie `/crate`) i aliasy podkomend ustawisz
w `command-settings.yml`.

## Uprawnienia

- `dccrates.admin` (domyślnie: op) - pełny dostęp administracyjny.
- `dccrates.open` (domyślnie: true) - otwieranie skrzynek.
- `dccrates.quickopen` (domyślnie: true) - SHIFT + PPM na skrzynkę: otwarcie za wszystkie klucze z listą nagród na czacie.
- `dccrates.reload` (domyślnie: op) - przeładowanie configu.
- `dccrates.give` (domyślnie: op) - wydawanie kluczy innym graczom (`/crates key give`, `/crates keyall`).
- `dccrates.pack` (domyślnie: op) - budowanie paczki zasobów komendą `/crates pack`.
- `dccrates.take` (domyślnie: op) - zabieranie kluczy (`/crates key remove`).
- `dccrates.redeem` (domyślnie: true) - odbiór nieodebranych kluczy (`/crates key redeem`).
- `dccrates.command.open` (domyślnie: op) - `/crates open` (otwarcie bez klucza).
- `dccrates.preview` (domyślnie: true) - `/crates preview`; `dccrates.preview.others` (op) - dla innego gracza.
- `dccrates.bypass.limit` (domyślnie: false) - pomija limity wygranych nagród.
- `dccrates.bypass.cooldown` (domyślnie: false) - pomija cooldowny skrzynek i nagród.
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
- **ModelEngine** (opcjonalnie, sprawdzone z R4.2.0) - modele na blokach skrzynek (patrz
  „Funkcje”). Całe API ModelEngine jest tylko w `integration/ModelEngineHook` (+ `ModelEngineBridge`);
  bez ModelEngine plugin działa normalnie, a przycisk w edytorze pokazuje „Wyłączone”. Przy
  starcie w konsoli: `Detected: ModelEngine (<wersja>)`.
- **Nexo** (opcjonalnie, sprawdzone z 1.30.2) - wygląd kluczy z przedmiotów Nexo (patrz „Funkcje”)
  i kopiowanie paczki ROLL do Nexo (`clone-on-build`). API Nexo jest tylko w
  `integration/NexoHook`; bez Nexo klucze mają materiał zapasowy, a przycisk modelu w edytorze
  klucza pokazuje „Wyłączone”. Przy starcie w konsoli: `Detected: Nexo (<wersja>)`.
  Bloki i meble Nexo mogą też być blokami skrzynek (klik otwiera, zniszczenie zablokowane).
- **PacketEvents** (opcjonalnie, 2.15+) - przy `hologram.mode: auto` / `packets` hologramy są
  wysyłane pakietami: każdy gracz w zasięgu `visibility-distance` widzi własny tekst z własnymi
  placeholderami. API PacketEvents jest tylko w `integration/PacketEventsHook`; bez niego hologramy
  są zwykłymi encjami. Przy starcie w konsoli: `Detected: packetevents (<wersja>)`.

## Pliki konfiguracyjne

Każdy plik ma klucz `version` - przy starcie/reloadzie brakujące klucze są dopisywane
automatycznie z domyślnego pliku (razem z komentarzami), istniejące wartości zostają.

- `config.yml` - ustawienia ogólne, logi, animacja, hologramy, masowe otwieranie.
  - `crate.min-free-slots` - najmniej wolnych slotów ekwipunku potrzebnych do otwarcia skrzynki
    (domyślnie 1, `0` = bez sprawdzania).
  - `logging.info` / `logging.debug` / `logging.warn` - poziomy logów w konsoli
    (zastąpiły dawne `log-level`, migrowane automatycznie).
  - `hologram` - wygląd hologramów (TextDisplay): `enabled`, `line-spacing`, `background`
    (`transparent`, `default` albo kolor ARGB `#80000000`), `shadow`, `see-through`, `scale`,
    `offset.x/y/z` (domyślne dla skrzynek bez własnej pozycji z edytora), `facing` (`NORTH|EAST|SOUTH|WEST`), `billboard-type`
    (`FIXED|CENTER|HORIZONTAL|VERTICAL`), `alignment` (`LEFT|CENTER|RIGHT`),
    `visibility-distance` (w blokach) i `update-interval-ticks` (odświeżanie tekstu).
    Dawne `line-offset-y` i `refresh-interval-ticks` są migrowane do `offset.y`
    i `update-interval-ticks`.
  - `effects` - efekty skrzyń: `player-distance`; `particles` (`interval-ticks`, `default-particle`,
    `default-shape`, `size`, `speed`, `types` - lista do wyboru, bez cząsteczek wymagających danych
    jak `DUST`); `rewards` (`default-count`, `max-count`, `height`, `radius`, `scale`, `orbit-speed`,
    `bob-height`, `update-ticks`, `swap-seconds`, `swap-ticks`, `swap-stagger-ticks`,
    `visibility-distance`).
  - `key-template` - domyślna nazwa (`name`) i lore (`lore`) kluczy bez własnych (patrz „Szablon
    wyglądu kluczy”).
  - `nexo-model` - modele Nexo na skrzynkach: `enabled`, `offset.x/y/z` (od środka spodu bloku,
    domyślnie `y: 0.5`), `scale`, `display-transform` (domyślnie `NONE` jak meble Nexo;
    `FIXED`, `HEAD`, `GROUND`, `GUI`...; przy `FIXED` modele mebli zwykle leżą),
    `view-range`, `check-interval-ticks`, `yaw-step`, `hidden-block` (materiał bloku ustawiany, gdy
    w „Materiał bloku” kliknięto przedmiot Nexo).
  - `modelengine` - modele ModelEngine na skrzynkach: `enabled`, `offset.x/y/z` (od środka
    spodu bloku), `idle-animation` i `open-animation` (`""` = bez animacji), `animation-speed`,
    `lerp-in`/`lerp-out` (płynne wejście/wyjście w sekundach), `render-radius` (w blokach),
    `click-opens`, `yaw-step`.
  - `animation.roll` - animacja ROLL: `duration-ticks` (czas przewijania), `frame-interval-ticks`
    (co ile ticków nowa klatka), `spin-slots` (o ile slotów przesuwa się pasek),
    `claim-timeout-seconds` (po ilu sekundach nieodebrana nagroda trafia do gracza). Dźwięki:
    `animation.sound-tick*` (przejście slotu pod wskaźnikiem) i `animation.sound-finish*`.
  - `number-formatting` - zapis liczb (liczba sztuk, ile kluczy zostało, `x<n>` w tytule):
    `mode` 0 (`1,000.42`), 1 (`1K`) albo 2 (surowo), `formatted`, `short`, `currency-symbol`.
  - `resource-pack` - paczka zasobów okna ROLL: `description`, `min-format`/`max-format`,
    `namespace`, `build-on-start` (budowanie przy starcie i po `/crates reload`), `zip-folder`
    i `zip-file-name` (domyślnie `plugins/dcCrates/generated-pack/dccrates-pack.zip`, obok plik
    `.sha1`), `hide-warning-button` (przezroczysty przycisk z trójkątem w rogu okien dialogowych)
    i `clone-on-build` (`use`, `path` - kopia do np. `plugins/Nexo/pack/external_packs`).
    Paczkę trzeba dać graczom (np. przez Nexo albo `server.properties`); bez niej okno ROLL
    pokazuje puste znaki zamiast paska.
- `menus/roll.yml` - wygląd okna ROLL: tytuł (`title`, `mass-title`), format nazwy nagrody
  (`reward-name`, `amount-suffix`; bez nazwy nagrody pokazywana jest nazwa przedmiotu w języku
  gracza), `reward-name-scale` (powiększenie nazwy nad paskiem 1-4, domyślnie 2 - czcionka
  Minecrafta z polskimi literami, zapisana w paczce), `mass-reward-names` (nazwa nagrody nad
  każdym rzędem paska przy masowym otwieraniu, domyślnie `true`), `mass-reward-names-big` (te nazwy
  powiększone jak nad paskiem - `reward-name-scale`; `false` = zwykły tekst), `visible-slots`, `scale` (powiększenie paska, ikon i ramki 1-4, domyślnie 2 - zapisane
  w paczce, więc po zmianie gracze potrzebują nowej paczki), `top-padding` / `result-top-padding`
  (odstęp od góry okna kręcenia / wygranej w px, spycha treść na środek ekranu), `mass-top-padding`
  (odstęp okna kręcenia przy masowym otwieraniu, domyślnie 0 - okna w trakcie kręcenia nie da się
  przewinąć, bo każda klatka to nowe okno, więc wszystkie rzędy muszą zmieścić się na ekranie),
  `rarity-opacity-top` / `rarity-opacity-bottom` (półprzezroczyste tło rzadkości w slocie:
  krycie w % u góry i u dołu, domyślnie 20 i 70 - gradient zapisany w paczce),
  `frames-per-row` (najwięcej ramek w rzędzie okna wygranej przy masowym otwieraniu, domyślnie 5),
  `frame-count-scale` (wielkość liczby sztuk w prawym dolnym rogu ramki wygranej względem zwykłego
  tekstu, 1.0-2.0, domyślnie 1.5; zapisana w paczce), `strip-count-scale` (wielkość liczby sztuk
  w prawym dolnym rogu slotów paska, 0.5-1.0, domyślnie 0.75; zapisana w paczce),
  kolory (`colors.*`: pasek, tło slotu bez rzadkości, wskaźnik, końcówki, liczba sztuk;
  `#FFFFFF` = oryginalne kolory tekstur), przycisk `skip-button`, napisy ile kluczy zostało
  (`keys-left-one`/`-few`/`-many`, `no-keys-left`) i przyciski `claim-button`,
  `open-again-button` (`text`, `width`). Kolory działają po `/crates reload`, bez nowej paczki
  (tekstury są barwione kolorem tekstu). Wszystkie elementy to tekstury Minecrafta: pasek
  szybkiego wyboru (`gui/sprites/hud/hotbar.png`, komórki przesuwają się razem z nagrodami),
  ramka wybranego slotu (`gui/sprites/hud/hotbar_selection.png`), końcówki paska z ramki
  osiągnięcia (`gui/sprites/advancements/task_frame_unobtained.png`). Ramka wygranej to ten sam
  wybrany slot paska (slot z hotbara pod wskaźnikiem) powiększony 3×, z tłem rzadkości w środku.
- `icons.yml` - ikony przedmiotów w oknie ROLL. `block-models: true` (domyślnie): bloki są
  rysowane w 3D jak w ekwipunku z modeli Minecrafta (pełne bloki, schody, płyty, płoty, z
  barwieniem trawy i liści), `block-model-detail` (ostrość ikon 3D 1-4, domyślnie 3 - ok. 9 MB
  ikon w paczce; mniej = mniejsza paczka, ale bloki w ramce wygranej bardziej rozmyte);
  bloki bez takiego modelu (skrzynie, drzwi, kwiaty) i reszta
  przedmiotów dostają płaską teksturę według dalszej części pliku. Tekstury, definicje
  przedmiotów i modele bloków są wbudowane w jar (z `default-pack-26.4` przy budowaniu).
  `nexo-items: true` (domyślnie): przedmioty Nexo (np. klucze z `material: nexo:<id>`) mają w oknie
  ROLL własną teksturę zamiast ikony materiału (klucze dcCrates jako nagrody są rozpoznawane po
  swoim `nexo:<id>` z `keys.yml`, bo nie mają danych Nexo). Tekstura jest czytana z plików Nexo przy budowaniu
  paczki: `Pack.texture`, pierwsza z `Pack.textures` albo `layer0` modelu z `Pack.model`
  (`plugins/Nexo/items/**.yml` i `plugins/Nexo/pack/assets/`). Modele 3D bez `layer0` (np. z
  Blockbench) są renderowane do ikony 3D z modelu w paczce Nexo, w ujęciu z `display.gui` (jak w
  ekwipunku), także z obróconymi elementami. Po dodaniu przedmiotu w Nexo: `/crates reload` i nowa paczka dla graczy.
  `player-heads: true` (domyślnie): głowy graczy ze skinem (także głowy z innych pluginów, np. miniony)
  mają ikonę 3D z warstwą czapki. Głowa nie ma tekstury w plikach gry, więc przy budowaniu paczki skin
  każdej nagrody-głowy jest pobierany z `textures.minecraft.net` (tylko ten host) i zapisywany w
  `cache/heads/`. Głowa z samą nazwą / UUID gracza dostaje skin z profilu uzupełnionego przez Mojang.
  Po dodaniu nowej nagrody-głowy: `/crates pack` i nowa paczka dla graczy. W konsoli przy budowaniu:
  `Ikony głów w paczce ROLL: X/Y` i ostrzeżenie dla każdej pominiętej głowy.
- `command-settings.yml` - nazwa, opis i aliasy komendy `/crates` (wcześniej sekcja
  `command` w `config.yml`, przenoszona automatycznie) oraz dodatkowe aliasy każdej
  podkomendy (`subcommands`) i akcji `/crates key ...` (`key-subcommands`).
  Zmiana nazwy/aliasów głównej komendy wymaga restartu, aliasy podkomend działają po reloadzie.
- `messages.yml` - wszystkie komunikaty (MiniMessage, HEX, PlaceholderAPI). Każda wiadomość
  to sekcja z kanałami: `message` (czat, prefix dodawany automatycznie), `message-list`
  (kilka linii, bez auto-prefixu - użyj `<prefix>`), `actionbar`, `title`, `subtitle`,
  `time-title`, `time-subtitle` (`"0.5;2;0.5"` w sekundach). Stary zapis jako zwykły string
  nadal działa (traktowany jak `message`). Domyślny prefix (klucz `prefix`) to pomarańczowy
  gradient `SKRZYNKI |`. Fragmenty tekstu (lore, linie hologramu, prompty
  edytora) pozostają zwykłymi stringami. Błędy zaczynają się od `<error-prefix>` (czerwony
  `BŁĄD |` z klucza `error-prefix`) i wtedy nie dostają zwykłego prefixu. Domyślny styl:
  żółty tekst, wartości na biało; w menu tytuł czarny pogrubiony, nazwy przycisków
  `#fcb138` pogrubione, opis w liniach `• ...` i na dole `Kliknij | żeby ...`. Nowy styl
  dostają tylko nowo wygenerowane pliki - żeby go zobaczyć na istniejącym serwerze, usuń
  `messages.yml` i folder `menus/` (wygenerują się od nowa).
- `menus/<menu>.yml` - każde menu we własnym pliku (tytuł, rozmiar, sloty, przedmioty, nazwy,
  lore): `preview`, `mass-open-select`, `mass-open-confirm`, `mass-open-animation`,
  `main-menu`, `key-list`, `crate-list`, `crate-description`, `hologram-lines`,
  `rarity-select`, `reward-edit`, `item-flags` (flagi przedmiotu nagrody: `flag-slots`
  nazwa flagi → slot, `-1` ukrywa flagę, `flag-descriptions` - opis flagi w `<description>`,
  przedmiot włączonej / wyłączonej flagi, status),
  `crate-open-commands`, `command-list`, `reward-list`,
  `crate-editor`, `key-editor`, `model-select` (lista modeli Nexo / ModelEngine do wyboru:
  przedmiot i opis pozycji, wyróżnienie wybranego, strony, powrót, wyszukiwarka `search-*`
  w prawym górnym rogu - klik pyta o fragment ID w oknie dialogowym, prawy klik czyści
  wyszukiwanie, `no-results-*` gdy nic nie pasuje), `animation-select` (lista
  animacji modelu ModelEngine: etykiety `role-*`, strony, powrót do listy modeli), `key-select`
  i `crate-select` (wybór klucza skrzynki / powiązanej skrzyni: ikoną jest prawdziwy przedmiot
  klucza / blok skrzyni, `entry-name` i opis z `<id>` i `<name>`, wyróżnienie wybranego,
  strony, powrót) (oraz `roll` -
  opis niżej). Stary wspólny `gui.yml` jest przy
  pierwszym starcie rozdzielany na te pliki z zachowaniem zmian i zmieniany na `gui.yml.old`.
  Każde menu edytora (listy skrzynek i kluczy, edytory, nagrody, hologram, opis, komendy,
  wybór rzadkości) ma przycisk powrotu do menu głównego edytora: slot w `main-menu-slot`
  pliku menu (`-1` = bez przycisku), wygląd wspólny w `menus/global.yml`
  (`main-menu-button`: `material`, `name`, `lore`). Edytor skrzynki i edytor klucza mają też
  przycisk „« Powrót” do swojej listy. Domyślny układ edytorów: przyciski rzędami od slotu 10
  (skrzynka: 10–16, 19–25, 28–31 w menu 54-slotowym; klucz: 10–16 w menu 27-slotowym),
  powrót w lewym dolnym rogu (45 / 18), menu główne pośrodku dolnego rzędu (49 / 22),
  usuwanie w prawym dolnym rogu (53 / 26). Edytory nie mają przycisku
  zapisu: każda zmiana zapisuje się od razu, a zamknięcie menu zapisuje skrzynkę / klucz
  jeszcze raz.
- `crates/<id>.yml` - definicja jednej skrzynki i jej nagród, osobny plik na każdą skrzynkę
  (nazwa pliku = ID skrzynki; generowany, edytowalny też z GUI). Usunięcie skrzynki usuwa jej plik.
  Stary wspólny `crates.yml` jest przy starcie rozdzielany na osobne pliki (istniejące pliki nie są
  nadpisywane) i zostaje jako kopia `crates.yml.old`.
- `keys.yml` - definicje kluczy (generowany, edytowalny też z GUI). `material` to zwykły
  materiał (`TRIPWIRE_HOOK`) albo przedmiot Nexo (`nexo:<id>`).
- `rarities.yml` - poziomy rzadkości nagród (nazwa, świecenie, waga, `color` - tło slotu
  w animacji ROLL; brak = `colors.default-slot` z `menus/roll.yml`) - plik startowy
  z domyślnymi wartościami, edytowalny ręcznie (obecnie brak osobnego GUI edytora).
- `data.db` - baza SQLite z lokalizacjami fizycznych bloków skrzynek.

## Budowanie

Wymagana Java 25. Projekt zawiera wrapper Gradle 9.9.4. Tekstury ikon dla animacji ROLL są
oraz slotu, wskaźnika i ramki są dołączane do jara z folderu `../default-pack-26.4` (obok
projektu); bez niego jar się zbuduje, ale okno ROLL nie pokaże ikon przedmiotów, a slot,
wskaźnik i ramka dostaną proste tekstury zastępcze.

```
./gradlew clean build
```

Jar trafia do `build/libs/dcCrates-<wersja>.jar` (wersja w `gradle.properties`).
