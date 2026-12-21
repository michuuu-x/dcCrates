# Changelog

Wszystkie znaczące zmiany w tym projekcie będą dokumentowane w tym pliku.

## [Unreleased]

Ukończone zadania od ostatniej wersji: 1/3

### feat (poświata wygranej w animacji WORLD)
- Wylosowana nagroda w animacji WORLD dostaje poświatę (glow) po zatrzymaniu taśmy. Włącznik `animation.world.glow` i kolor `animation.world.glow-color` (`#RRGGBB`, domyślnie `#FFAC27`; puste = biały).
- Cząsteczki przy wygranej można wyłączyć: `animation.world.particles: false`.
- `config.yml` w wersji 8 - nowe klucze dopisują się same do starych plików.

### build
- **Wersja `0.1.0-b25`** (3 ukończone zadania od `0.1.0-b24`). Jar: `build/libs/dcCrates-0.1.0-b25.jar`.

### fix (głowy z samą nazwą / UUID w animacji ROLL)
- Głowy z innych pluginów (np. miniony), które mają w profilu tylko nazwę albo UUID gracza bez tekstury, dalej nie miały ikony w ROLL. Teraz przy budowaniu paczki ich profil jest uzupełniany przez Mojang (poza głównym wątkiem, z limitem czasu) i skin trafia do ikony. Klucz ikony takiej głowy pochodzi z UUID / nazwy, więc pasuje do przedmiotu nagrody.
- Konsola mówi, co się stało z głowami: `Ikony głów w paczce ROLL: X/Y` (INFO) oraz ostrzeżenie dla każdej głowy pominiętej (bez profilu, bez skina, skin spoza `textures.minecraft.net`, błąd pobierania).

### fix (głowy graczy w animacji ROLL)
- Nagrody-głowy (`PLAYER_HEAD`, np. głowy minionów z innych pluginów) nie miały ikony w animacji ROLL - slot był pusty. Głowa nie ma tekstury w plikach gry (klient rysuje ją ze skina), więc atlas ikon jej nie zawierał. Teraz przy budowaniu paczki plugin bierze skiny głów z nagród wszystkich skrzynek, pobiera je z `textures.minecraft.net` (tylko ten host, cache w `cache/heads/`) i rysuje z nich ikonę 3D z warstwą czapki, jak w ekwipunku. Przełącznik `player-heads` w `icons.yml` (domyślnie włączony). Po dodaniu nowej nagrody-głowy zbuduj paczkę (`/crates pack`).

### feat (funkcje z ExcellentCrates: limity, cooldowny, klucze, komendy, API)
- **Limity wygranych nagród** - globalny (wspólny dla serwera) i na gracza, zapisywane w bazie (`reward_stats`). Wyczerpana nagroda przestaje wypadać, a zamiast niej może wypaść **nagroda zastępcza** (inna nagroda skrzynki). Limity liczą się już przy losowaniu, więc działają też w masowym i szybkim otwieraniu. SHIFT + PPM na przycisku limitu zeruje liczniki. Pomija je `dccrates.bypass.limit`.
- **Cooldowny nagród** - globalny i gracza, tryb `codziennie` (do `cooldowns.daily-reset-time` w strefie `cooldowns.timezone`) albo własny czas w sekundach. Pomija je `dccrates.bypass.cooldown`.
- **Cooldowny skrzynek** w bazie (`crate_cooldowns`) - globalny i gracza (przycisk "Cooldown skrzynki" w edytorze, komunikaty `crate.cooldown-global` / `crate.cooldown-player`). Czas wyświetlany jako `1h 5m 3s` (części w `messages.yml: time.*`), także w `crate.open-limit-reached` (`<time>`).
- **Ogłoszenia wygranych** na czacie, włączane per nagroda (`reward.broadcast`).
- **Opis nagrody** niezależny od lore przedmiotu (edytowany jak opis skrzynki).
- **Lore podglądu** pokazuje opis, pozostałe wygrane (globalne i gracza), cooldown, niedostępność i nagrodę zastępczą.
- **Sortowanie nagród** w edytorze (waga, rzadkość, nazwa, ID) - kolejność zapisuje się na stałe.
- **Strony podglądu** - więcej nagród niż slotów = przyciski poprzedniej / następnej strony (`menus/preview.yml`).
- **Anty-spam kliknięć** w skrzynkę (`crate.interact-cooldown-ms`, domyślnie 500 ms).
- **Historia otwarć** do pliku (`history.log`, format daty `history.date-format`) i/lub konsoli.
- **Nieodebrane klucze** - klucze dla gracza offline albo bez miejsca w ekwipunku czekają w bazie (`unclaimed_keys`); wydawane same po wejściu (`keys.auto-redeem-on-join`) albo przez `/crates key redeem`. Dotyczy `/crates key give` (teraz też dla graczy offline) i `/crates keyall`.
- **Nowe komendy**: `/crates open <skrzynia> [gracz]` (bez klucza), `/crates preview <skrzynia> [gracz]`, `/crates assign <skrzynia>` (wskazany blok / mebel Nexo), `/crates key remove <gracz> <id> <ilość>`, `/crates key redeem`. Nowe uprawnienia: `dccrates.command.open`, `dccrates.preview`, `dccrates.preview.others`, `dccrates.take`, `dccrates.redeem`, `dccrates.bypass.limit`, `dccrates.bypass.cooldown`.
- **Placeholdery `%dccrates_...%`** - rozszerzenie PlaceholderAPI, a bez PlaceholderAPI podstawiane wewnętrznie w wiadomościach i hologramach (lista w `docs.md`).
- **Bloki i meble Nexo** jako prawdziwe bloki skrzynek - kliknięcie otwiera skrzynkę, zniszczenie jest blokowane.
- **Hologramy PacketEvents** (`hologram.mode: auto`) - wysyłane pakietami, z osobnym tekstem i PlaceholderAPI dla każdego gracza; bez PacketEvents zwykłe encje.
- **Publiczne API** - `DcCratesApi` w ServicesManager (skrzynki, klucze, losowanie, otwieranie) oraz zdarzenia `CrateOpenEvent` (anulowalne) i `RewardWinEvent`.
- **Edytor rzadkości** w menu głównym (`menus/rarity-list.yml`, `menus/rarity-edit.yml`): nazwa, waga, kolor, poświata, dodawanie i usuwanie.
- **Edytor nagrody** ma nowy rząd przycisków: limity, cooldowny, nagroda zastępcza, ogłoszenie, opis (`menus/reward-edit.yml` ma 4 rzędy - niezmieniony układ przechodzi sam).
- **Animacja WORLD** pokazuje nazwę nagrody (TextDisplay) nad każdym przedmiotem taśmy; nazwa podąża za przedmiotem i rośnie razem z wygraną (`animation.world.names`, tekst `animation.world-name`).
- Migracje: `config.yml` v7, `messages.yml` v6, menu v15, nowe tabele w bazie tworzą się same.

### build
- **Wersja `0.1.0-b24`** (3 ukończone zadania od `0.1.0-b23`). Jar: `build/libs/dcCrates-0.1.0-b24.jar`.

### feat (system wag nagród)
- Nagrody mają teraz **wagę** zamiast "szansy w %" (jak w ExcellentCrates): szansa na wylosowanie = `waga / suma wag nagród skrzynki`, więc wagi nie muszą sumować się do 100. Waga `0` = nagroda nigdy nie wypada (dalej jest w podglądzie z szansą 0%), waga ujemna zapisuje się jako 0.
- Lore nagrody w podglądzie i animacjach pokazuje **realną, wyliczoną szansę** (wcześniej surową wartość wpisaną przy nagrodzie). W edytorze nagród lore pokazuje dodatkowo wagę i sumę wag (`item.reward-lore-weight`). Liczby idą przez `number-formatting`.
- Przy włączonym "Rarity Weights" szansa w lore uwzględnia też wagę rzadkości.
- W edytorze nagrody przycisk "Szansa" zastąpił przycisk "Waga" (`slot-weight` w `menus/reward-edit.yml`): waga / suma wag i realna szansa. Slot i materiał starego przycisku przechodzą same.
- Skrzynka bez żadnej nagrody z wagą > 0 nie otwiera się i nie zabiera klucza (komunikat `crate.no-rewards`) - dotyczy zwykłego, natychmiastowego, masowego i szybkiego otwierania.
- Migracja: klucz `chance` w `crates/<id>.yml` jest czytany jako waga i przy zapisie zamieniany na `weight` (losowanie działa tak samo jak wcześniej). `messages.yml` (v5): klucze `editor.*-chance*` zastąpione `editor.reward-weight-updated`, `editor.prompt-reward-weight(-edit)`; dopisany `item.reward-lore-weight`.

### feat (automatyczne zamykanie menu ruletki GUI)
- W trybie animacji `GUI` (pojedyncze i masowe otwieranie) menu ruletki po wylosowaniu zostawało otwarte, aż gracz sam je zamknął. Teraz zamyka się samo po `close-delay-ticks` (domyślnie `40` = 2 s na obejrzenie wygranej, `0` = zostaje otwarte) w `menus/opening.yml` i `menus/mass-open-animation.yml`. Nie zamyka menu, jeśli gracz otworzył w międzyczasie inne. Klucz dopisywany sam do istniejących plików.

### fix (liczba sztuk w slotach paska)
- Liczba sztuk w slotach paska kręcenia ROLL była za duża i wychodziła poza slot (np. `60` nachodziło na sąsiedni slot). Teraz jest mniejsza (domyślnie 0,75 zwykłego tekstu) i stoi w prawym dolnym rogu pola przedmiotu, z 1 px odstępu od krawędzi z prawej i od dołu. Wielkość ustawia nowy klucz `strip-count-scale` w `menus/roll.yml` (0.5-1.0, zapisany w paczce: po zmianie nowa paczka dla graczy).

### build
- **Wersja `0.1.0-b23`** (3 ukończone zadania od `0.1.0-b22`). Jar: `build/libs/dcCrates-0.1.0-b23.jar`.

### fix (liczba sztuk w ramce wygranej)
- Liczba sztuk w ramce wygranej ROLL była 2× większa od zwykłego tekstu i dotykała krawędzi wnętrza ramki. Teraz jest mniejsza (domyślnie 1,5×) i stoi dokładnie w prawym dolnym rogu wnętrza ramki, z 2 px odstępu od krawędzi z prawej i od dołu. Wielkość ustawia nowy klucz `frame-count-scale` w `menus/roll.yml` (1.0-2.0, zapisany w paczce: po zmianie nowa paczka dla graczy).

### fix (nazwy nagród pod ramkami przy podmienionej czcionce)
- Nazwy pod ramkami wygranej ROLL rozjeżdżały się (pierwsze w prawo, ostatnie w lewo), gdy paczka zasobów serwera podmienia czcionkę Minecrafta na węższą: plugin liczył szerokość nazw według czcionki vanilla. Nazwy w rysunku okna (pod ramkami, nad rzędami paska i powiększona nazwa nad paskiem) używają teraz własnej czcionki paczki pluginu ze znakami ASCII z kopii `ascii.png` (nowa czcionka `reward_text`), więc szerokość zawsze się zgadza. Znaki spoza ASCII (polskie litery) dalej z czcionki klienta.

### feat (blokada zamykania menu ruletki GUI)
- W trybie animacji `GUI` (pojedyncze i masowe otwieranie) menu ruletki nie da się zamknąć (Escape / E), dopóki się kręci - otwiera się z powrotem. Po zatrzymaniu ruletki można je zamknąć normalnie. Wyjście z serwera, śmierć czy otwarcie innego menu przez serwer nie są blokowane. Nowy klucz `lock-while-rolling` (domyślnie `true`) w `menus/opening.yml` i `menus/mass-open-animation.yml`, dopisywany sam do istniejących plików.

### build
- **Wersja `0.1.0-b22`** (3 ukończone zadania od `0.1.0-b21`). Jar: `build/libs/dcCrates-0.1.0-b22.jar`.

### fix (ikona skrzyni z modelem Nexo w menu)
- Lista skrzynek (`/crates list`) i wybór skrzyni w edytorze klucza pokazywały materiał bloku skrzyni - przy modelu Nexo to ukryty blok (`nexo-model.hidden-block`, np. bariera). Teraz skrzynia z modelem Nexo ma w menu ikonę przedmiotu Nexo, a bez Nexo (albo bez modelu) dalej materiał bloku.

### feat (odstęp od góry przy masowym otwieraniu)
- Nowy klucz `mass-top-padding` w `menus/roll.yml` (domyślnie `0`, migracja do wersji 5): odstęp od góry okna kręcenia przy masowym otwieraniu. Wcześniej kilka rzędów używało `top-padding: 70` i nie mieściło się na ekranie, a okna w trakcie kręcenia nie da się przewinąć (każda klatka animacji to nowe okno, które zaczyna od góry).

### fix (nazwy nagród nie na środku ramki)
- Nazwy pod ramkami wygranej (i nad rzędami paska) nie były na środku: szerokość liczona była dla całej nazwy jako pogrubionej, gdy pogrubiona była tylko jej część (np. `<bold>KLUCZ</bold>` z szablonu klucza), a błąd przesuwał też kolejne nazwy w linii. Szerokość jest teraz liczona fragmentami nazwy, każdy ze swoim pogrubieniem, tak jak liczy ją klient.

### build
- **Wersja `0.1.0-b21`** (3 ukończone zadania od `0.1.0-b20`). Jar: `build/libs/dcCrates-0.1.0-b21.jar`.

### fix (skaczące paski przy masowym losowaniu)
- Nazwy nagród nad rzędami paska były liczone za wąsko, gdy przedmiot miał nazwę w komponencie `item_name` (np. przedmioty Nexo - liczona była nazwa materiału, np. „Paper”) albo pogrubienie. Za szeroka linia zawijała się w oknie i spychała paski w dół. Teraz szerokość bierze nazwę z `item_name` i liczy pogrubione znaki jako szersze.

### fix (klucze Nexo jako nagrody w oknie ROLL)
- Klucze dcCrates z `material: nexo:<id>` wrzucone jako nagroda pokazywały w oknie ROLL ikonę materiału (np. papieru), bo klucz celowo nie ma danych Nexo i Nexo go nie rozpoznaje. Teraz ikona jest brana z przedmiotu Nexo przypisanego do klucza w `keys.yml`.

### fix (ikony modeli 3D Nexo w oknie ROLL)
- Przedmioty Nexo z modelem 3D (np. z Blockbench, tekstury pod kluczami `"0"`, `"1"` zamiast `layer0`) były w oknie ROLL pomijane i pokazywały ikonę materiału (np. papieru). Teraz ikona jest renderowana z modelu w paczce Nexo (`plugins/Nexo/pack/assets`), z obróconymi elementami i ujęciem z `display.gui` - tak jak w ekwipunku, w małej i dużej wersji. Ten sam model = jeden znak w paczce.

### build
- **Wersja `0.1.0-b20`** (3 ukończone zadania od `0.1.0-b19`). Jar: `build/libs/dcCrates-0.1.0-b20.jar`.

### feat (przedmiot Nexo jako materiał bloku)
- Przedmiot Nexo, który nie jest blokiem (np. mebel na papierze), kliknięty przy wyborze „Materiał bloku” w edytorze skrzynki nie jest już odrzucany komunikatem „Ten przedmiot nie jest blokiem”. Zostaje modelem Nexo skrzynki, a materiał bloku zmienia się na nowy klucz `nexo-model.hidden-block` w `config.yml` (domyślnie `BARRIER`). Nowy komunikat `editor.block-material-nexo-model`.

### fix (model Nexo leżał na skrzynce)
- Model Nexo na skrzynce był rysowany w trybie `FIXED` (jak w ramce), przez co modele mebli Nexo (z obrotem `display.fixed` pod ramkę na podłodze) leżały na plecach. Domyślny `nexo-model.display-transform` to teraz `NONE` - tak samo jak meble Nexo. Migracja `config.yml` do wersji 6 zamienia `FIXED` na `NONE`.

### fix (duże nazwy w masowym losowaniu)
- Nazwy nagród nad rzędami paska przy masowym otwieraniu były zwykłym, małym tekstem. Teraz używają tej samej powiększonej czcionki co nazwa nad paskiem przy pojedynczym otwieraniu (`reward-name-scale`). Nowy klucz `mass-reward-names-big` w `menus/roll.yml` (`false` = zwykły tekst).

### build
- **Wersja `0.1.0-b19`** (3 ukończone zadania od `0.1.0-b18`). Jar: `build/libs/dcCrates-0.1.0-b19.jar`.

### feat (model Nexo na skrzynce)
- Nowy przycisk „Model Nexo” w edytorze skrzynki (`slot-nexo-model` w `menus/crate-editor.yml`, slot 34): wybór przedmiotu Nexo z listy (z teksturami i wyszukiwarką), SHIFT + klik obraca, prawy klik usuwa. Przedmiot stoi na każdym bloku skrzynki jako ItemDisplay.
- Nowa sekcja `nexo-model` w `config.yml` (`enabled`, `offset`, `scale`, `display-transform`, `view-range`, `check-interval-ticks`, `yaw-step`) i komunikaty `editor.nexo-model-saved` / `-cleared` / `-yaw-updated`.
- W `crates/<id>.yml` nowe klucze `nexo-model-id` i `nexo-model-yaw`.

### refactor (osobny plik na każdą skrzynkę)
- Każda skrzynka jest zapisywana w osobnym pliku `plugins/dcCrates/crates/<id>.yml` (nazwa pliku = ID skrzynki) zamiast we wspólnym `crates.yml`. Usunięcie skrzynki usuwa jej plik.
- Migracja: istniejący `crates.yml` jest przy starcie rozdzielany na osobne pliki (bez nadpisywania istniejących), a stary plik zostaje jako `crates.yml.old`.

### feat (okno ROLL: nazwy w masowym losowaniu, tekstury Nexo, pełny ekwipunek)
- Masowe otwieranie w oknie ROLL pokazuje nad każdym rzędem paska nazwę nagrody pod wskaźnikiem (wcześniej nazwa była tylko przy pojedynczym otwieraniu). Nowy klucz `mass-reward-names` w `menus/roll.yml` (domyślnie `true`).
- Przedmioty Nexo w oknie ROLL mają własną teksturę zamiast ikony materiału (np. papieru). Tekstury są czytane z plików Nexo (`Pack.texture`, `Pack.textures`, `layer0` z `Pack.model`) i dodawane do paczki dcCrates. Nowy klucz `nexo-items` w `icons.yml` (domyślnie `true`).
- Blokada otwierania przy pełnym ekwipunku: przy mniej niż `crate.min-free-slots` (nowy klucz w `config.yml`, domyślnie 1) wolnych slotach otwieranie (każdy tryb) jest przerywane z komunikatem `crate.inventory-full`, zanim zostanie pobrany klucz.

### build
- **Wersja `0.1.0-b18`** (3 ukończone zadania od `0.1.0-b17`). Jar: `build/libs/dcCrates-0.1.0-b18.jar`.

### feat (lista modeli: tekstury i wyszukiwarka)
- Lista modeli Nexo pokazuje każdy model jako prawdziwy przedmiot Nexo (z teksturą) zamiast papieru. Nowy klucz `entry-use-model-item` w `menus/model-select.yml` (modele ModelEngine dalej używają `entry-material`).
- Przycisk wyszukiwania w prawym górnym rogu listy modeli (`search-*`, domyślnie slot 8): klik pyta o fragment ID w oknie dialogowym (`editor.prompt-model-search`), prawy klik czyści wyszukiwanie; bez wyników pokazuje się `no-results-*`.
- Powrót z listy animacji ModelEngine wraca na tę samą stronę i wyszukiwanie listy modeli (wcześniej po zmianie strony wracał na pierwszą otwartą).

### style (prefiks wiadomości)
- Domyślny prefiks wiadomości to teraz `SKRZYNKI |` (zamiast `DCCRATES |`), w tym samym pomarańczowym gradiencie.
- `messages.yml` w wersji 4: stary domyślny prefiks `DCCRATES |` jest automatycznie podmieniany na nowy. Prefiks zmieniony przez admina zostaje bez zmian.

### fix (drgania animacji WORLD)
- Przedmioty ruletki `WORLD` (ItemDisplay) trzęsły się: dostawały teleport co tick z wygładzaniem trwającym dokładnie 1 tick, więc każdy nierówno doręczony pakiet zatrzymywał przedmiot i kazał mu potem przeskoczyć. Wygładzanie ruchu i skali trwa teraz `frame-ticks` + nowe `animation.world.smoothing-ticks` (domyślnie 2), więc klient płynnie goni cel.
- Transformacja (skala) jest wysyłana tylko wtedy, gdy się zmienia (wjazd i zjazd na krawędziach), a nie co tick dla każdego przedmiotu, co restartowało interpolację i dokładało pakiety.

### build
- **Wersja `0.1.0-b17`** (3 ukończone zadania od `0.1.0-b16`). Jar: `build/libs/dcCrates-0.1.0-b17.jar`.

### fix (osobne menu animacji GUI)
- Animacja `GUI` kręciła się w oknie podglądu skrzynki, więc przyciski otwierania działały w trakcie losowania: kolejne kliknięcie zabierało następny klucz i uruchamiało drugą animację w tych samych slotach. Teraz ruletka ma własne menu `menus/opening.yml` (tytuł, rozmiar, wypełnienie, znaczniki slotu wygranej, `roulette-slots`, `final-slot`), w którym kliknięcia są zablokowane.
- `config.yml` w wersji 5: `animation.roulette-slots` i `animation.final-slot` przeniesione do `menus/opening.yml` (z wartościami admina; rozmiar menu rośnie, gdy sloty się nie mieszczą).

### refactor (wybór kształtu i cząsteczki efektów)
- Z okien wyboru kształtu i cząsteczki w efektach bloku zniknęła opcja „domyślny (z config.yml)”, która dublowała wartość z `config.yml`. Skrzynia bez własnej wartości ma podświetloną tę z `config.yml`.

### refactor (wybór trybu animacji)
- Z okna wyboru trybu animacji zniknęła opcja „domyślny (z config.yml)”, bo robiła to samo co tryb ustawiony w `config.yml`. Zostały GUI / WORLD / ROLL; skrzynia bez własnego trybu ma podświetlony (i pokazany w menu edytora) tryb z `animation.type`.

### build
- **Wersja `0.1.0-b16`** (3 ukończone zadania od `0.1.0-b15`). Jar: `build/libs/dcCrates-0.1.0-b16.jar`.

### feat (opisy opcji w oknach wyboru)
- Każdy przycisk w oknach wyboru edytora skrzyni, efektów i nagrody (tryb animacji, wagi rzadkości, kształt i cząsteczka efektu, typ nagrody, „domyślny (z config.yml)”) pokazuje po najechaniu opis, co robi. Teksty w nowej sekcji `choice-info` w `messages.yml` (stare pliki dostają ją automatycznie).

### fix (układ menu flag przedmiotu)
- Ostatnia flaga (`HIDE_ARMOR_TRIM`) stała na prawej ramce menu. Menu ma teraz 4 rzędy (`size: 36`): 7 flag w drugim rzędzie, `HIDE_ARMOR_TRIM` w trzecim pod `HIDE_ENCHANTS` (slot 19), powrót w slocie 31, menu główne w 27. Migracja menu do wersji 13 przestawia niezmieniony przez admina układ.

### fix (efekty na środku bloku)
- Cząsteczki i krążące nagrody były wyśrodkowane na rogu bloku skrzyni zamiast na jego środku (środek bloku przesuwany o pół bloku dwa razy). Teraz są na środku.

### build
- **Wersja `0.1.0-b15`** (3 ukończone zadania od `0.1.0-b14`). Jar: `build/libs/dcCrates-0.1.0-b15.jar`.

### feat (opisy flag przedmiotu)
- Menu „Flagi przedmiotu” pokazuje w opisie każdej flagi, co ona robi (nowe `flag-descriptions` i placeholder `<description>` w `menus/item-flags.yml`; migracja menu do wersji 12 dopisuje go do niezmienionego `flag-lore`).

### feat (wartości tylko w oknach dialogowych)
- Edytory nie pytają już o wartości na czacie: tekst i liczby wpisuje się w natywnym oknie dialogowym z polem tekstowym i przyciskami „Zapisz” / „Anuluj” (Esc = anuluj, wraca menu). Przy złej liczbie okno otwiera się ponownie z wpisanym tekstem.
- Zamiast przeklikiwania przycisku (klik = następny, prawy = poprzedni) kliknięcie otwiera okno wyboru z przyciskiem każdej opcji: kształt i cząsteczka efektów, tryb animacji, wagi rzadkości (z opcją „domyślny (z config.yml)”) oraz typ nagrody. Liczbę krążących nagród ustawia się suwakiem.
- `config.yml`: nowa sekcja `input-dialog` (`width`, `max-length`, `choice-columns`, `choice-button-width`, `lifetime-minutes`).
- `messages.yml` (wersja 3): nowe teksty okna w `input` (`title`, `label`, `save-button`, `choice-option`, `choice-current`, `range-format`, `prompt-*`), pytania `editor.prompt-*` bez `<prefix>` (migracja usuwa go sama), usunięte `input.prompt-hint`.
- Menu (wersja 12): opisy przycisków „żeby wybrać” zamiast „następny / poprzedni / żeby przełączyć” (migracja podmienia niezmienione linie).
- Usunięta komenda `/crates cancelinput` i nieużywana klasa `PaperNativeDialogInput`.

### feat (płynna animacja WORLD)
- Animacja WORLD przepisana: zamiast przedmiotów, które stały w miejscu i przeskakiwały na inne, taśma przedmiotów płynnie przesuwa się w bok (wygładzony teleport co klatkę) i łagodnie zwalnia (ease-out), aż na środku zatrzyma się nagroda.
- Przedmioty wjeżdżają i zjeżdżają na krawędziach przez płynną zmianę skali; przy każdym mijającym środek gra klik (`animation.sound-tick`).
- `config.yml` (wersja 4): nowe `animation.world.duration-ticks` i `frame-ticks`, `steps` oznacza teraz, o ile przedmiotów przesuwa się taśma. Usunięte `start-interval-ticks` i `max-interval-ticks` (migracja usuwa je same).

### build
- **Wersja `0.1.0-b14`** (3 ukończone zadania od `0.1.0-b13`). Jar: `build/libs/dcCrates-0.1.0-b14.jar`.

### feat (krążące nagrody a animacja WORLD)
- Krążące nagrody znikają na czas animacji WORLD nad tym blokiem (nie nachodzą na ruletkę) i wracają, z nowymi losowymi nagrodami, po jej końcu. Cząsteczki działają dalej.

### feat (efekty skrzyni)
- Edytor skrzynki: nowy przycisk „Efekty skrzyni” (`slot-effects`, domyślnie slot 33) otwiera nowe menu `menus/crate-effects.yml`.
- Cząsteczki wokół bloku: włącznik, 8 kształtów (`RING`, `HELIX`, `SPIRAL`, `SPHERE`, `PULSAR`, `BEACON`, `VORTEX`, `CUBE`) i wybór cząsteczki z listy w `config.yml`.
- Krążące nagrody: losowe nagrody skrzynki (`ItemDisplay`) krążą nad blokiem i co kilka sekund płynnie zmieniają się na inne; włącznik i liczba nagród.
- Nowa sekcja `effects` w `config.yml` (dopisuje się sama). Efekty działają tylko przy graczu w pobliżu, encje nie zapisują się w świecie.
- Nowe klasy: `service/CrateEffectsManager`, `service/ParticleShapeRenderer`, `config/EffectsSettings`, `model/ParticleShape`, `gui/CrateEffectsGui`. Zapis w `crates.yml` w sekcji `effects` skrzynki.
- `messages.yml`: nowe `editor.effects-*`.

### feat (klucze dla wszystkich online)
- Nowa komenda `/crates keyall <skrzynia> <ilość>` (alias `giveall` w `command-settings.yml`, uprawnienie `dccrates.give`): daje klucz powiązany ze skrzynią każdemu graczowi online. Zamiast skrzyni można podać ID klucza. Podpowiada ID skrzyń.
- Gracze dostają wiadomość i tytuł (`key.keyall-received`), wydający podsumowanie z liczbą graczy (`key.keyall-given`). Skrzynka bez klucza - `key.keyall-no-key`; ilość musi być większa od 0.
- `messages.yml`: nowe `command.usage-keyall`, `key.keyall-*`; `keyall` w liście podkomend `command.unknown-subcommand` (w nowych plikach).

### build
- **Wersja `0.1.0-b13`** (3 ukończone zadania od `0.1.0-b12`). Jar: `build/libs/dcCrates-0.1.0-b13.jar`.

### feat (usuwanie linii lore klucza)
- Edytor klucza: SHIFT + prawy klik na „Dodaj linię lore” usuwa ostatnią linię. Przy lore z szablonu klucz dostaje własne lore - szablon bez ostatniej linii (placeholdery dalej działają).
- `messages.yml`: nowe `editor.key-lore-removed`, `editor.key-lore-empty`.
- Migracja menu do wersji 11 dopisuje opis SHIFT + prawego kliku w `menus/key-editor.yml` pod linią o szablonie.

### feat (szablon nazwy i lore kluczy)
- Nowa sekcja `key-template` w `config.yml` (`name`, `lore`, placeholdery `<key_id>`, `<crate_name>`) - domyślny wygląd kluczy. Dopisuje się do istniejącego configu sama.
- Klucz bez własnej nazwy / lore (brak `display-name` / `lore` w `keys.yml`) używa szablonu; nowe klucze (z GUI i `/crates key create`) powstają bez własnych wartości.
- Edytor klucza: prawy klik na „Nazwa klucza” / „Dodaj linię lore” wraca do szablonu; pierwsza dodana linia lore zastępuje szablon. Przyciski pokazują źródło (`<source>`: własne / szablon).
- Migracja `keys.yml` do wersji 2: klucze z nieedytowaną nazwą (równą ID) i pustym lore przechodzą na szablon. Migracja menu do wersji 10 podmienia opisy przycisków nazwy i lore w `menus/key-editor.yml`, jeśli admin ich nie zmienił.
- `messages.yml`: nowe `editor.value-template`, `editor.key-name-template`, `editor.key-lore-template`.

### feat (pozycja hologramu per skrzynka)
- Edytor skrzynki: nowy przycisk „Pozycja hologramu” (`slot-hologram-offset`, domyślnie slot 32, `-1` ukrywa). Klik - wysokość Y, SHIFT + klik - X, prawy klik - Z (wartość na czacie), SHIFT + prawy klik - powrót do `hologram.offset` z `config.yml`.
- Własny offset zapisuje się w `crates.yml` jako `hologram-offset.x/y/z`; skrzynki bez niego dalej używają `hologram.offset` z `config.yml`. Hologramy na wszystkich blokach skrzynki przesuwają się od razu.
- `messages.yml`: nowe `editor.value-own`, `editor.prompt-hologram-offset-x/y/z`, `editor.hologram-offset-saved`, `editor.hologram-offset-reset` (dopisują się same).

### fix (wyłączanie animacji modelu)
- SHIFT + LPM na liście animacji nic nie robił dla animacji z `config.yml` (np. domyślne `open`), bo czyścił tylko animację wybraną w skrzynce. Teraz wyłącza animację używaną przez skrzynkę, także domyślną: skrzynka zapisuje `''` (bez animacji).
- `messages.yml`: `editor.model-animation-reset` zastąpione przez `editor.model-animation-cleared`.
- Migracja menu do wersji 9 podmienia opis SHIFT + LPM w `menus/animation-select.yml`, jeśli admin go nie zmienił.

### build
- **Wersja `0.1.0-b12`** (3 ukończone zadania od `0.1.0-b11`). Jar: `build/libs/dcCrates-0.1.0-b12.jar`.

### feat (flagi przedmiotu nagrody)
- Edycja nagrody: nowy przycisk „Flagi przedmiotu” (`slot-item-flags`, domyślnie slot 17, z ilością włączonych flag) otwiera nowe menu `menus/item-flags.yml`.
- Menu flag: przełączniki `HIDE_ENCHANTS`, `HIDE_ATTRIBUTES`, `HIDE_UNBREAKABLE`, `HIDE_DESTROYS`, `HIDE_PLACED_ON`, `HIDE_STORED_ENCHANTS`, `HIDE_DYE`, `HIDE_ARMOR_TRIM` (sloty w `flag-slots`, `-1` ukrywa flagę), inny przedmiot dla włączonej i wyłączonej flagi, status w opisie.
- Flagi zapisują się na przedmiocie nagrody, więc działają w podglądzie, animacjach i na przedmiocie, który dostaje gracz.
- Nowa klasa `gui/ItemFlagsGui`. Brakujące klucze `slot-item-flags-*` dopisują się do istniejącego `menus/reward-edit.yml` same.

### feat (wybór klucza i skrzyni z listy)
- Edytor skrzynki: „Powiązany klucz” otwiera listę kluczy (nowe menu `menus/key-select.yml`) zamiast pytania o ID na czacie. Klucze mają wygląd swojego przedmiotu, wybrany świeci.
- Edytor klucza: „Powiązana skrzynia” otwiera listę skrzyń (nowe menu `menus/crate-select.yml`, ikoną jest blok skrzyni); prawy klik czyści powiązaną skrzynię (wcześniej `-` na czacie).
- Nowa klasa `gui/IdSelectGui` - wspólna lista do wyboru klucza / skrzyni (strony, powrót, menu główne).
- `messages.yml`: usunięte nieużywane `editor.prompt-crate-key` i `editor.prompt-key-linked-crate`.
- Migracja menu do wersji 8 podmienia opisy tych przycisków (`slot-key-lore`, `slot-linked-crate-lore`), jeśli admin ich nie zmienił.

### style (układ edytorów)
- `menus/crate-editor.yml`: menu powiększone do 54 slotów, przyciski rzędami od slotu 10 (nazwa, klucz, model, hologram, nagrody, opis, przedmiot skrzyni / czas i tryb animacji, powiąż / odepnij blok, materiał bloku, wagi rzadkości, podgląd / odrzucenie, uprawnienie, komendy, limity). Powrót w slocie 45, menu główne 49, usuwanie 53.
- `menus/key-editor.yml`: przyciski w jednym rzędzie 10–16 (przedmiot, model, nazwa, lore, świecenie, wirtualny, powiązana skrzynia). Powrót 18, menu główne 22, usuwanie 26.
- Migracja menu do wersji 7 przestawia sloty na serwerach tylko wtedy, gdy admin nie zmieniał żadnego slotu ani rozmiaru edytora.

### feat (czyszczenie animacji modelu)
- Lista animacji modelu (`menus/animation-select.yml`): SHIFT + LPM na wybranej animacji czyści jej wybór dla skrzynki (bezczynność i/lub otwarcie) - wraca animacja z `config.yml`. Zwykły klik już tylko ustawia animację (bez przełączania).
- `entry-lore`: linijka „Kliknij ustawioną, żeby wrócić do config.yml” zamieniona na „SHIFT + LPM | wyczyść wybraną animację” (migracja menu do wersji 6 podmienia ją, jeśli admin jej nie zmienił).

### build
- **Wersja `0.1.0-b11`** (3 ukończone zadania od `0.1.0-b10`). Jar: `build/libs/dcCrates-0.1.0-b11.jar`.

### feat (animacje modelu z listy)
- SHIFT + PPM na modelu ModelEngine w liście modeli otwiera nowe menu `menus/animation-select.yml` z animacjami tego modelu (strony, powrót do listy modeli na tę samą stronę).
- Klik animacji ustawia animację bezczynności skrzynki, prawy klik - animację otwarcia; ponowny klik ustawionej animacji wraca do `config.yml`. Animacje są per skrzynka: `model-idle-animation` i `model-open-animation` w `crates.yml` (brak = `modelengine.idle-animation` / `open-animation`).
- Zmiana lub usunięcie modelu kasuje animacje wybrane dla poprzedniego modelu.
- `menus/model-select.yml`: nowy klucz `animations-hint` (podpowiedź SHIFT + PPM przy modelach ModelEngine). `menus/crate-editor.yml`: placeholdery `<idle>` i `<open>` w `slot-model-lore`.
- `messages.yml`: `editor.model-idle-animation-saved`, `editor.model-open-animation-saved`, `editor.model-animation-reset`.

### refactor
- Wspólne stronicowanie list (modele, animacje) w nowej klasie `gui/AbstractListGui`.

### feat (modele z listy i klucze z Nexo)
- Nowe menu wyboru modelu `menus/model-select.yml`: lista modeli jako papier z ID modelu, ze stronami, wyróżnieniem aktualnego modelu, powrotem do edytora i przyciskiem menu głównego.
- Edytor skrzynki: przycisk „Model ModelEngine” otwiera listę wczytanych modeli ModelEngine zamiast pytania o ID na czacie. Usunięte nieużywane `editor.prompt-model-id` i `editor.model-not-found` z `messages.yml`.
- Klucze z wyglądem przedmiotów Nexo: `material: nexo:<id>` w `keys.yml` i w `/crates key create <id> nexo:<id>` (z podpowiedziami). Klucz dostaje materiał i komponenty przedmiotu Nexo (model, tekstura...) bez danych Nexo; bez Nexo - materiał zapasowy.
- Edytor klucza: nowy przycisk „Model klucza” (`slot-model` w `menus/key-editor.yml`, domyślnie slot 11) - klik otwiera listę przedmiotów Nexo, prawy klik usuwa model. Upuszczenie przedmiotu Nexo na „Przedmiot klucza” też ustawia `nexo:<id>`.
- `messages.yml`: `editor.key-model-saved`, `editor.key-model-cleared`, `editor.nexo-unavailable`.
- API Nexo tylko w `integration/NexoHook`. W konsoli `Detected: Nexo (<wersja>)`.

### build
- Zależność `compileOnly` `com.nexomc:nexo:1.30.2` z repozytorium Nexo (`exclusiveContent`).
- `paper-plugin.yml`: Nexo z `join-classpath: true` (nadal ładowane po dcCrates).
- **Wersja `0.1.0-b10`** (3 ukończone zadania od `0.1.0-b9`). Jar: `build/libs/dcCrates-0.1.0-b10.jar`.
- Zależność `compileOnly` `com.ticxo.modelengine:ModelEngine:R4.2.0` z repozytorium Lumine (`exclusiveContent` - inne repozytoria nie są o nią pytane); repozytorium extendedclip ograniczone do grupy `me.clip`.

### feat (integracja z ModelEngine)
- Model ModelEngine na bloku skrzynki, ustawiany per skrzynka w edytorze (nowy przycisk „Model ModelEngine”, `slot-model` w `menus/crate-editor.yml`): klik - ID modelu, SHIFT + klik - obrót, prawy klik - usunięcie. Zapis w `crates.yml` (`model-id`, `model-yaw`).
- Model gra w kółko animację bezczynności, a przy otwarciu skrzynki przez gracza z kluczem - animację otwarcia. Klik w hitbox modelu działa jak klik w blok skrzynki.
- Modele są stawiane przy starcie, po powiązaniu bloku, po zmianie w edytorze, po `/crates reload` i po przeładowaniu modeli w ModelEngine (`/meg reload`); znikają po odpięciu bloku, usunięciu skrzynki i wyłączeniu pluginu.
- `config.yml`: nowa sekcja `modelengine` (`enabled`, `offset`, `idle-animation`, `open-animation`, `animation-speed`, `lerp-in`, `lerp-out`, `render-radius`, `click-opens`, `yaw-step`).
- `messages.yml`: `editor.prompt-model-id`, `editor.model-saved`, `editor.model-cleared`, `editor.model-yaw-updated`, `editor.model-not-found`, `editor.model-unavailable`.
- `paper-plugin.yml`: ModelEngine jako opcjonalna zależność (ładowany przed dcCrates). W konsoli `Detected: ModelEngine (<wersja>)`.
- API ModelEngine tylko w `integration/ModelEngineHook` i `ModelEngineBridge` - bez ModelEngine na serwerze plugin działa jak wcześniej.

### style (teksty w stylu SuperiorSkyblock2)
- `messages.yml`: żółty tekst z białymi wartościami po pomarańczowym prefiksie; błędy mają osobny czerwony prefiks `BŁĄD |` (nowy klucz `error-prefix`, wstawiany przez `<error-prefix>` - taka wiadomość nie dostaje już zwykłego prefiksu). Prompty edytora zaczynają się od prefiksu, lore kluczy i nagród w liniach `• Etykieta: wartość`, podpowiedzi „Kliknij | żeby …”.
- Wszystkie `menus/*.yml`: czarne pogrubione tytuły wielkimi literami, nazwy przycisków `#fcb138` pogrubione (ważniejsze `#fc7544`, dodawanie zielone, usuwanie czerwone), opis w liniach `• tekst`, wartości `#fcb138`, na dole „Kliknij | żeby …” w pomarańczowym gradiencie, przy usuwaniu „OSTRZEŻENIE!”, powrót „⏴ Powrót”, tło z czarnych szyb.
- `menus/roll.yml`: tytuł okna `#fcb138` pogrubiony, liczba pozostałych kluczy żółto-biała.
- Istniejące pliki na serwerze nie są zmieniane - nowy styl pojawi się po usunięciu `messages.yml` i folderu `menus/`.

### feat (SHIFT + PPM - otwarcie za wszystkie klucze)
- SHIFT + PPM na bloku skrzynki pomija podgląd i animację: skrzynka otwiera się od razu za wszystkie klucze gracza, a na czacie przychodzi nagłówek z liczbą otwarć i lista wylosowanych nagród (zgrupowanych, z liczbą trafień, od najczęstszej).
- `config.yml`: nowa sekcja `quick-open` (`enabled`, `max-amount` - `0` = bez limitu).
- `messages.yml`: `crate.quick-open-summary`, `crate.quick-open-reward`, `crate.no-rewards` (skrzynka bez nagród - klucze nie są wtedy pobierane).
- Nowe uprawnienie `dccrates.quickopen` (domyślnie true) w `paper-plugin.yml`.

### fix (nagrody przy pełnym ekwipunku)
- Przedmioty z nagród, które nie zmieściły się w ekwipunku, przepadały. Teraz lądują na ziemi pod graczem (każdy sposób otwierania).

### fix (pasek ROLL zatrzymuje się dokładnie na slocie)
- Każdy rząd paska zatrzymywał się w losowym miejscu slotu (do prawie pół slotu w bok), więc wskaźnik stał na wylosowanej nagrodzie, ale nie na środku jej slotu. Losowe przesunięcie usunięte - nagroda zatrzymuje się dokładnie pod wskaźnikiem.
- Po zakończeniu przewijania pokazywana jest jeszcze klatka końcowa z paskiem w spoczynku, a okno wygranej pojawia się klatkę później (wcześniej ostatnia klatka mogła być tuż przed zatrzymaniem).

### fix (obrys paska wystający przy rogach końcówek)
- W oknie kręcenia przy zewnętrznych rogach obu końcówek wystawał czarny obrys paska. Ramka osiągnięcia ma ścięte rogi i w rzędach górnej i dolnej linii paska zaczyna się 2 px od krawędzi tekstury, a komórki były pomijane dopiero przed 1 px. Teraz komórki wchodzące w ten margines nie są rysowane (to miejsce i tak zakrywa końcówka i sąsiednia komórka).

### refactor (edytory bez przycisku „Zapisz zmiany”)
- Edytor skrzynki i edytor klucza nie mają już przycisku „Zapisz zmiany” - każda zmiana i tak zapisuje się od razu, a zamknięcie menu zapisuje skrzynkę / klucz jeszcze raz (oprócz sytuacji, gdy właśnie je usunięto).
- Pliki menu w wersji 5: migracja usuwa klucze `slot-save*` z `menus/crate-editor.yml` i `menus/key-editor.yml`; nieużywany komunikat `editor.saved` usunięty z domyślnego `messages.yml`.

### fix (okno wygranej: dolna linia ramki i podwójne przyciski)
- Ramka wygranej ma ciemną linię także na dole (kopia górnej linii wskaźnika; tekstura wskaźnika z gry jej nie ma).
- „Odbierz” w oknie wygranej i „Pomiń” w oknie kręcenia były rysowane dwa razy (raz w liście, raz jako przycisk wyjścia). Teraz są tylko jako przycisk wyjścia na dole (działa też Esc); „Otwórz ponownie” zostaje nad nim.

### fix (edytor skrzynki nie wracał po wpisaniu wartości)
- Po wpisaniu na czacie nazwy skrzynki, ID klucza, czasu animacji albo limitu otwarć (czas / ilość) edytor skrzynki otwiera się ponownie z nową wartością - wcześniej menu zostawało zamknięte.
- Po anulowaniu wpisywania („anuluj” / „cancel” albo przycisk „Anuluj”) i po wpisaniu złej liczby wraca menu, z którego padło pytanie (każde menu edytora), zamiast zostawiać gracza bez menu.

### chore
- `AGENTS.md` z powrotem w katalogu głównym projektu (zgodnie z zasadą „Always add AGENTS.md to the project”); folder `.agents/` z trzema identycznymi kopiami (`AGENTS.md`, `AGENTS1.md`, `AGENTS2.md`, wszystkie równe workspace'owemu `MOJE-PROJEKTY/AGENTS.md`) usunięty.
- Nowy `.gitignore`: `build/`, `.gradle/`, `.idea/`, `*.iml`, `out/`.

### feat (większa nazwa nad paskiem i osobne przyciski otwierania)
- Nazwa nagrody nad paskiem w oknie kręcenia jest pisana powiększoną czcionką Minecrafta (nowy klucz `reward-name-scale` w `menus/roll.yml`, 1-4, domyślnie 2). Czcionka jest składana z definicji zwykłej czcionki gry (`font/include/default.json` i `space.json` wbudowane w jar z `default-pack-26.4`), więc ma te same znaki, łącznie z polskimi; tekstury znaków bierze klient. Wymaga nowej paczki zasobów.
- Podgląd skrzynki: zamiast jednego przycisku z trzema trybami (LPM / SHIFT + LPM / PPM) są trzy osobne przyciski - „Otwórz z animacją” (slot 38), „Otwórz bez animacji” (40) i „Otwórz masowo” (42), każdy na zwykłe kliknięcie. Klucze `open-animation-*`, `open-instant-*`, `open-mass-*` w `menus/preview.yml` (slot `-1` = bez przycisku).
- Pliki menu w wersji 4: migracja usuwa stare klucze `open-slot`, `open-item-*` z `menus/preview.yml`.

### fix (komórki wystające za końcówki paska)
- Podczas kręcenia komórka paska przy samej krawędzi wystawała z zewnętrznej strony końcówek, bo tekstura ramki osiągnięcia ma 1 px przezroczystego marginesu. Komórki wychodzące za widoczną część końcówki nie są już rysowane (to miejsce i tak zakrywa końcówka i sąsiednia komórka).

### fix (tło rzadkości przy krawędzi slotu)
- Tło rzadkości zaczynało się za ciemną krawędzią slotu z tekstury hotbara, więc z lewej i u góry zostawał pusty pasek (w ramce wygranej powiększony 3×). Teraz tło pokrywa całe pole przedmiotu 16×16 w pasku i całą dziurę wskaźnika w ramce; jasna krawędź z prawej i u dołu zostaje jak w grze. Wymaga nowej paczki zasobów u graczy.

### feat (materiał bloku z ekwipunku)
- Materiał bloku skrzynki wybiera się kliknięciem przycisku „Materiał bloku”, a potem kliknięciem bloku we własnym ekwipunku (dolna część okna edytora) zamiast trzymania go w ręce. Przedmiot, który nie jest blokiem, jest odrzucany z wiadomością `editor.block-material-not-block`.
- `messages.yml`: nowe `editor.pick-block-material` i `editor.block-material-not-block` zamiast `editor.hold-block-material-required`.
- Pliki menu w wersji 3: migracja zmienia niezmieniony domyślny opis przycisku „Materiał bloku” w `menus/crate-editor.yml`.

### feat (dodawanie nagrody z ekwipunku)
- Nagrodę dodaje się kliknięciem przedmiotu we własnym ekwipunku (dolna część okna listy nagród) zamiast trzymania go w ręce i klikania „Dodaj nagrodę”. Dodawany jest cały kliknięty stos (z komponentami), potem jak dotąd pytanie o szansę. Klik w „Dodaj nagrodę” pokazuje teraz podpowiedź (`editor.pick-reward-item` w `messages.yml` zamiast `editor.hold-item-required`).
- Pliki menu w wersji 2: migracja zmienia niezmieniony domyślny opis przycisku „Dodaj nagrodę” w `menus/reward-list.yml` na nowy.

### feat (powrót z edytorów do list)
- Edytor skrzynki ma przycisk „« Powrót” do listy skrzynek (`slot-back`, domyślnie 41), a edytor klucza - do listy kluczy (`slot-back`, domyślnie 26). Wygląd w `slot-back-material`, `-name`, `-lore` w `menus/crate-editor.yml` i `menus/key-editor.yml`; nowe klucze dopisują się same do istniejących plików.

### feat (przycisk menu głównego w edytorze)
- Każde menu edytora ma przycisk „« Menu główne” (kompas), który wraca do menu głównego `/crates`. Wcześniej listy skrzynek i kluczy oraz edytory skrzynki i klucza nie miały żadnego powrotu, a podmenu wracały tylko o jeden poziom.
- Nowy plik `menus/global.yml` (ustawienia wspólne dla menu): wygląd przycisku w `main-menu-button`. Slot w każdym pliku menu: `main-menu-slot` (`-1` = bez przycisku), dopisywany automatycznie do istniejących plików.
- Kliknięcie obsługuje centralnie `InventoryListener`; przycisk wstawia `AbstractCrateGui`.

### fix (stara paczka u graczy po starcie)
- Paczka budowana w tle przy starcie serwera była gotowa kilka sekund po Nexo, więc Nexo wysyłało graczom poprzednią wersję. Okno ROLL rysowało wtedy znaki nowej wersji starymi teksturami: ramka wygranej bez koloru rzadkości, biały kwadrat zamiast wskaźnika, pełne kolory slotów. Przy starcie paczka jest znowu budowana od razu (w tle tylko `/crates reload` i `/crates pack`).
- `paper-plugin.yml`: Nexo jako opcjonalna zależność z `load: AFTER` - startuje po dcCrates, gdy skopiowana paczka jest już na miejscu.
- Log po skopiowaniu paczki przypomina o przeładowaniu jej w docelowym pluginie.

### feat (ramka wygranej z tekstur hotbara)
- Ramka wygranej to teraz wybrany slot paska szybkiego wyboru (slot z `hud/hotbar.png` pod `hud/hotbar_selection.png`) powiększony 3×, zamiast ramki na przedmiot z drewna i skóry. W środku to samo półprzezroczyste tło rzadkości z gradientem co w pasku (`rarity-opacity-top`/`-bottom`).
- Tekstury `block/birch_planks` i `block/item_frame` nie są już używane w oknie ROLL.

### feat (pasek ROLL z tekstur hotbara)
- **Pasek slotów jak pasek szybkiego wyboru**: komórki z `hud/hotbar.png` przesuwają się razem z nagrodami i tworzą ciągły pasek, wskaźnik to `hud/hotbar_selection.png` ustawiony jak w grze, a końcówki paska to ramka osiągnięcia `advancements/task_frame_unobtained.png` (zachodzą 2 px na pasek).
- **Przejrzyste tło rzadkości**: zamiast jednolitego wypełnienia z kryciem 80% (prawie nieprzejrzystego) wnętrze slotu ma gradient przezroczystości - nowe klucze `rarity-opacity-top` (20%) i `rarity-opacity-bottom` (70%) w `menus/roll.yml` zastępują `rarity-opacity`.
- `menus/roll.yml` w wersji 4: migracja zmienia niezmienione domyślne `colors.strip` i `colors.panel` na `#FFFFFF` (oryginalne kolory tekstur) i usuwa `rarity-opacity`.

### fix (ostre bloki w ramce wygranej)
- **Rozmyty blok w ramce wygranej**: ikona 3D była renderowana w 64 px i rozciągana przez klienta 2,5-4×, więc piksele tekstury wychodziły nierówne. Teraz każda ikona 3D ma dwie wersje renderowane osobno w wysokiej rozdzielczości: do slotu i do ramki (`font/icons/big/`). Ostrość ustawia nowy klucz `block-model-detail` w `icons.yml` (1-4, domyślnie 3 = ok. 9 MB ikon w paczce).
- Nad paskiem i pod ramką pokazywała się nazwa materiału (`DIRT`), bo edytor zapisuje ją jako nazwę nagrody dodanej z przedmiotu bez nazwy. Taka nazwa jest teraz traktowana jak brak nazwy - okno ROLL pokazuje nazwę przedmiotu w języku gracza.

### perf
- Paczka zasobów (start, `/crates reload`, `/crates pack`) budowana w tle zamiast na głównym wątku - render ikon 3D trwa kilka sekund i zatrzymywał serwer. Do końca budowania okno ROLL używa poprzednich ikon; `/crates pack` wysyła nową wiadomość `command.pack-building`, a wynik po zakończeniu.
- Ikony w pamięci trzymane jako gotowe PNG zamiast obrazów.

### refactor (zgodność z AGENTS.md)
- **Jeden plik na menu**: wspólny `gui.yml` rozdzielony na `menus/<menu>.yml` (16 plików, każdy z `version`). Przy pierwszym starcie stary `gui.yml` z serwera jest rozdzielany na nowe pliki z zachowaniem zmian admina i zmieniany na `gui.yml.old`; kod menu bez zmian (`GuiConfig` składa pliki w pamięci).
- W plikach menu komentarz przy każdym kluczu, kolory `<red>` zamienione na `<color:#f01f1f>`, a dwukropki, myślniki i nawiasy na `<dark_gray>`; w opisie trybu animacji w edytorze dopisany tryb ROLL.
- **Tylko pakiety warstwowe**: `animation/` (`CrateOpenAnimation`, `ItemDisplayRouletteAnimation`), `dialog/InputRequestService` i `hologram/HologramManager` -> `service/`; `dialog/PaperNativeDialogInput` -> `gui/`; `hook/PlaceholderApiHook` -> `integration/`; `storage/` (`DatabaseManager`, repozytoria) -> `model/`. Usunięty pusty folder `{config,model,...}` po błędnym `mkdir`.

### feat (bloki 3D i sloty w oknie ROLL)
- **Bloki jako ikony 3D jak w ekwipunku**: plugin rysuje je z modeli Minecrafta (definicje `items/*.json` i `models/block/**` z `default-pack-26.4` wbudowane w jar) - obrót i skala z `display.gui`, cieniowanie ścian, barwienie trawy (mapa kolorów) i liści, przezroczyste szkło; działa dla pełnych bloków, schodów, płyt, płotów itd. Bloki z modelem specjalnym (skrzynie, drzwi) zostają płaskie. Przełącznik `block-models` w `icons.yml` (brak klucza = włączone).
- **Tło rzadkości z kryciem 80%**: slot wygląda jak w ekwipunku (bez barwienia), a w jego środku jest tło w kolorze rzadkości - nowy klucz `rarity-opacity` w `menus/roll.yml` (domyślnie 80 %).
- **Większe okno wygranej**: ramka 72 px (×skala) zamiast 60, przedmiot w niej mniejszy (40 px zamiast 48 - ok. 55% ramki, jak w ramce w świecie); osobny odstęp od góry okna wygranej `result-top-padding` (35), okno kręcenia `top-padding` domyślnie 70.
- **Naprawione okno wygranej przy masowym otwieraniu**: ramki nie mieściły się w szerokości okna, linia się zawijała i ramki nachodziły na siebie. Okno jest teraz tak szerokie jak rząd ramek, a przy większej liczbie nagród ramki idą w kolejne rzędy (nowy klucz `frames-per-row`, domyślnie 5; ograniczane tak, żeby rząd zmieścił się w oknie).
- `menus/roll.yml` w wersji 3: nowe klucze dopisywane same, stare wartości domyślne (`top-padding: 45`, `colors.default-slot: '#B6B6B6'`) zamieniane na nowe (70, `'#8B8B8B'`).

### feat (powiększone okno ROLL)
- **Większe okno ROLL na środku ekranu**: nowe klucze w `menus/roll.yml` (wersja 2, dopisywane same) - `scale` (domyślnie 2: pasek, sloty, wskaźnik, ikony, cyfry i ramka wygranej 2× większe; tekstury powiększane bez wygładzania, więc zostają ostre) i `top-padding` (domyślnie 45 px odstępu od góry okna, żeby pasek był na środku ekranu, a nie u góry).

### fix
- Nad paskiem i pod ramką wygranej pokazywała się nazwa materiału (`GRASS_BLOCK`), gdy nagroda nie miała własnej nazwy - teraz nazwa przedmiotu w języku gracza (np. "Blok trawy").
- **Okno ROLL się nie otwierało**
- **Okno ROLL się nie otwierało** (`IllegalArgumentException: Dialogs that pause the game must use after_action values that unpause it`): oba okna ROLL mają teraz `pause(false)`, bo Paper nie pozwala na pauzujące okno z `after_action: NONE`.
- Gdy okna ROLL nie da się pokazać, otwieranie kończy się od razu wydaniem nagród (z ostrzeżeniem w konsoli) - wcześniej gracz tracił pobrany klucz, a jego zawieszona sesja blokowała kolejne otwieranie ROLL do restartu.

### style
- **Tekstury Minecrafta w oknie ROLL**: slot nagrody to slot ekwipunku (`gui/sprites/container/slot.png`, barwiony kolorem rzadkości), wskaźnik to ramka wybranego slotu paska szybkiego wyboru (`gui/sprites/hud/hotbar_selection.png`), a ramka z wygraną to ramka na przedmiot złożona jak w grze z `block/birch_planks` i `block/item_frame` (zamiast tekstur rysowanych przez plugin). Wymiary paska dopasowane do paska szybkiego wyboru (slot 18 px co 20 px). Usunięte klucze `colors.frame-border` / `colors.frame-background`, `colors.default-slot` domyślnie `#B6B6B6` (szary jak w ekwipunku).

### feat
- **Animacja otwierania ROLL w oknie dialogowym** (`animation.type: ROLL` albo per-skrzynka w edytorze: domyślny -> GUI -> WORLD -> ROLL). Pasek slotów z tłem w kolorze rzadkości i liczbą sztuk przewija się i zwalnia pod grubszą, pustą w środku ramką-wskaźnikiem, nad paskiem nazwa nagrody pod wskaźnikiem, przycisk "Pomiń". Potem okno wygranej: przedmiot powiększony w ramce, nazwa, ile kluczy zostało (polska odmiana) i przyciski "Odbierz" / "Otwórz ponownie" (bez kluczy zostaje sam "Odbierz"). Masowe otwieranie w trybie ROLL: rząd paska na skrzynkę i ramki obok siebie w wyniku.
- Nagrody ROLL wydawane dopiero przy odbiorze; nieodebrane trafiają do gracza same po `animation.roll.claim-timeout-seconds`, przy wyjściu z serwera i przy wyłączeniu pluginu.
- **Paczka zasobów pluginu** (`config.yml` -> `resource-pack`): czcionki z teksturami okna, ikonami przedmiotów (tekstury Minecrafta wbudowane w jar, mapowanie w nowym `icons.yml`) i cyframi; budowana przy starcie i po `/crates reload`, zip z `.sha1`, opcjonalna kopia do Nexo i przezroczysty przycisk ostrzeżenia w rogu okien dialogowych.
- Komenda `/crates pack` (uprawnienie `dccrates.pack`) - budowanie paczki na żądanie.
- Nowy plik `menus/roll.yml` (napisy, kolory, przyciski okna ROLL) i klucz `color` w `rarities.yml` (tło slotu; dopisywany domyślnym rzadkościom przez migrację v2).
- Sekcja `number-formatting` w `config.yml` i `NumberFormatter` (liczby w oknie ROLL).

### build
- **Wersja `0.1.0-b9`** (3 ukończone zadania od `0.1.0-b8`). Jar: `build/libs/dcCrates-0.1.0-b9.jar`.
- **Wersja `0.1.0-b8`** (3 ukończone zadania od `0.1.0-b7`). Jar: `build/libs/dcCrates-0.1.0-b8.jar`.
- **Wersja `0.1.0-b7`** (3 ukończone zadania od `0.1.0-b6`). Jar: `build/libs/dcCrates-0.1.0-b7.jar`.
- Do jara dołączane `font/include/default.json` i `space.json` z `default-pack-26.4` (folder `vanilla-fonts/`).
- **Wersja `0.1.0-b6`** (3 ukończone zadania od `0.1.0-b5`). Jar: `build/libs/dcCrates-0.1.0-b6.jar`.
- **Wersja `0.1.0-b5`** (3 ukończone zadania od `0.1.0-b4`). Jar: `build/libs/dcCrates-0.1.0-b5.jar`.
- **Wersja `0.1.0-b4`** (3 ukończone zadania od `0.1.0-b3`). Jar: `build/libs/dcCrates-0.1.0-b4.jar`.
- Do jara dołączane `gui/sprites/hud/hotbar.png` i `gui/sprites/advancements/task_frame_unobtained.png` (zamiast `container/slot.png`).
- **Wersja `0.1.0-b3`** (3 ukończone zadania od `0.1.0-b2`). Jar: `build/libs/dcCrates-0.1.0-b3.jar`.
- Do jara dołączane z `default-pack-26.4`: `items/*.json`, `models/block/**/*.json` (folder `vanilla-models/`) i `textures/colormap/grass.png`.
- **Wersja `0.1.0-b2`** (3 ukończone zadania od `0.1.0-b1`). Jar: `build/libs/dcCrates-0.1.0-b2.jar`.
- Do jara dołączane także `gui/sprites/container/slot.png` i `gui/sprites/hud/hotbar_selection.png` z `default-pack-26.4`.
- **Gradle 9.9.4** (wrapper był 9.9.1), zgodnie z nowym `AGENTS.md`; `AGENTS.md` w projekcie zaktualizowany do kopii z workspace.
- Tekstury `item/`, `block/` i `font/ascii.png` z `default-pack-26.4` dołączane do jara (`vanilla-textures/`).
- `config.yml` v3 (nowe sekcje `animation.roll`, `number-formatting`, `resource-pack` dopisywane automatycznie).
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

### feat (dostosowanie do AGENTS.md)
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
