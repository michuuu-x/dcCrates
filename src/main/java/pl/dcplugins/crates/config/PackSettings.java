package pl.dcplugins.crates.config;

/**
 * Ustawienia paczki zasobów z config.yml -> resource-pack.
 *
 * @param description       opis paczki w pack.mcmeta
 * @param minFormat         najniższy obsługiwany format paczki
 * @param maxFormat         najwyższy obsługiwany format paczki
 * @param namespace         przestrzeń nazw czcionek i tekstur w paczce
 * @param buildOnStart      czy budować paczkę przy starcie serwera i po /crates reload
 * @param zipFolder         folder pliku zip (względem folderu serwera albo bezwzględny)
 * @param zipFileName       nazwa pliku zip, zawsze z rozszerzeniem .zip
 * @param hideWarningButton czy podmienić przycisk z trójkątem ostrzeżenia w rogu okna na przezroczysty
 * @param cloneOnBuild      czy kopiować gotową paczkę do innego pluginu
 * @param clonePath         folder kopii (względem folderu serwera albo bezwzględny); pusty = brak kopii
 */
public record PackSettings(
        String description,
        int minFormat,
        int maxFormat,
        String namespace,
        boolean buildOnStart,
        String zipFolder,
        String zipFileName,
        boolean hideWarningButton,
        boolean cloneOnBuild,
        String clonePath) {
}
