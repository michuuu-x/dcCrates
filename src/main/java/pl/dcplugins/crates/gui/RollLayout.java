package pl.dcplugins.crates.gui;

/**
 * Wymiary okna animacji ROLL w pikselach GUI, dopasowane do tekstur Minecrafta: pasek szybkiego wyboru
 * (komórka 20x22 px z hud/hotbar.png), ramka wybranego slotu 24x23 px i ramka osiągnięcia 26x26 px na końcach.
 * Treść okna to linie tekstu po {@link DialogAtlas#LINE} px, więc każdy rząd paska i każda ramka zaczyna się na
 * początku linii, a elementy mają stałe przesunięcie w dół (offset) względem tego początku.
 * <p>
 * Pionowo jak w grze: komórka 1 px pod wskaźnikiem, przedmiot 3 px pod górą komórki, końcówki wyśrodkowane.
 */
final class RollLayout {

    /** Komórka paska (hud/hotbar.png od x=2, co 20 px) - kolejne komórki stykają się w ciągły pasek. */
    static final int CELL_WIDTH = 20;
    static final int CELL_HEIGHT = 22;
    static final int PITCH = CELL_WIDTH;
    static final int CELL_OFFSET = 2;
    /** Ikona przedmiotu 16 px w komórce: od lewej krawędzi komórki i od jej góry, jak w grze. */
    static final int ICON = 16;
    static final int ICON_INSET = 1;
    static final int ICON_OFFSET = CELL_OFFSET + 3;
    /** Środek ikony względem lewej krawędzi komórki (komórka nie jest symetryczna: jasna krawędź z prawej). */
    static final int CELL_CENTER = ICON_INSET + ICON / 2;
    /**
     * Tło w kolorze rzadkości: całe pole przedmiotu 16x16 (z ciemną krawędzią slotu u góry i z lewej, bez jasnej
     * z prawej i u dołu), żeby nie zostawał pusty pasek przy krawędzi.
     */
    static final int SLOT_INSIDE_X = ICON_INSET;
    static final int SLOT_INSIDE_Y = ICON_OFFSET - CELL_OFFSET;
    static final int SLOT_INSIDE = ICON;
    /** Wskaźnik: ramka wybranego slotu (hud/hotbar_selection.png), pusta w środku 16x16 od (4, 4). */
    static final int MARKER_WIDTH = 24;
    static final int MARKER_HEIGHT = 23;
    static final int MARKER_HOLE = 4;
    static final int MARKER_OFFSET = ICON_OFFSET - MARKER_HOLE;
    /**
     * Liczba sztuk ({@code strip-count-scale}) w prawym dolnym rogu pola przedmiotu w slocie, {@link #COUNT_MARGIN}
     * px od jego krawędzi: prawa krawędź cyfr (od lewej krawędzi komórki) i dolna krawędź cyfr (od góry linii).
     */
    static final int COUNT_MARGIN = 1;
    static final int COUNT_RIGHT = ICON_INSET + ICON - COUNT_MARGIN;
    static final int COUNT_BOTTOM = ICON_OFFSET + ICON - COUNT_MARGIN;
    /** Końcówki paska: ramka osiągnięcia (advancements/task_frame_unobtained.png), zachodzą 2 px na pasek. */
    static final int PANEL_WIDTH = 26;
    static final int PANEL_HEIGHT = 26;
    static final int PANEL_OFFSET = CELL_OFFSET + CELL_HEIGHT / 2 - PANEL_HEIGHT / 2;
    static final int PANEL_OVERLAP = 2;
    /**
     * Przezroczysty margines tekstury końcówki na wysokości obrysu paska: ramka ma ścięte rogi, więc w rzędach
     * górnej i dolnej czarnej linii komórki (2 px i 23 px od góry końcówki) jest widoczna dopiero od x=2 do x=23.
     */
    static final int PANEL_MARGIN = 2;
    /** Wysokość rzędu paska w liniach tekstu (27 px). */
    static final int ROW_LINES = 3;

    /**
     * Ramka z wygraną: wybrany slot paska szybkiego wyboru (slot z hud/hotbar.png pod wskaźnikiem) powiększony
     * {@link #FRAME_SCALE}×; przedmiot w środku dziury wskaźnika, trochę mniejszy od niej.
     */
    static final int FRAME_SCALE = 3;
    static final int FRAME = MARKER_WIDTH * FRAME_SCALE;
    /**
     * Ramka (w skali 1) ma 1 px więcej niż wskaźnik: tekstura wskaźnika nie ma ciemnej linii u dołu (w grze daje ją
     * pasek pod nim), więc ramka dostaje kopię górnej linii jako dolną.
     */
    static final int FRAME_BASE_HEIGHT = MARKER_HEIGHT + 1;
    static final int FRAME_HEIGHT = FRAME_BASE_HEIGHT * FRAME_SCALE;
    /** Tło rzadkości w ramce: cała dziura wskaźnika od (4, 4), 16x16 (jak pole przedmiotu w slocie). */
    static final int FRAME_INSIDE = MARKER_HOLE * FRAME_SCALE;
    static final int BIG_ICON = 40;
    static final int BIG_ICON_INSET = (FRAME - BIG_ICON) / 2;
    /**
     * Duże cyfry ({@code frame-count-scale}) w prawym dolnym rogu wnętrza ramki, {@link #BIG_COUNT_MARGIN} px od
     * jego krawędzi: prawa krawędź cyfr i dolna krawędź cyfr (bez pustego wiersza pod nimi w ascii.png).
     */
    static final int BIG_COUNT_MARGIN = 2;
    static final int BIG_COUNT_RIGHT = FRAME - FRAME_INSIDE - BIG_COUNT_MARGIN;
    static final int BIG_COUNT_BOTTOM = FRAME - FRAME_INSIDE - BIG_COUNT_MARGIN;
    /** Szerokość miejsca na jedną ramkę (z nazwą pod nią) i jej lewy margines. */
    static final int FRAME_PITCH = 82;
    static final int FRAME_MARGIN = (FRAME_PITCH - FRAME) / 2;
    static final int FRAME_LINES = (FRAME_HEIGHT + DialogAtlas.LINE - 1) / DialogAtlas.LINE;
    /** Najszersza nazwa pod ramką przy masowym otwieraniu. */
    static final int NAME_MAX_WIDTH = FRAME_PITCH - 2;

    private RollLayout() {
    }
}
