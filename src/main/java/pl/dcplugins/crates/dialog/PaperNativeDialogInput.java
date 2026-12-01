package pl.dcplugins.crates.dialog;

/*
 * UWAGA - KLASA REFERENCYJNA, NIEUŻYWANA DOMYŚLNIE W PLUGINIE.
 *
 * Paper od wersji 1.21.6 udostępnia natywne "Dialogi" Minecrafta (io.papermc.paper.dialog.*,
 * io.papermc.paper.registry.data.dialog.*) pozwalające wyświetlić graczowi okno z polem
 * tekstowym/numerycznym bezpośrednio w kliencie (bez czatu).
 *
 * Ten plugin domyślnie używa prostszego i stabilnego mechanizmu opartego o czat
 * (zobacz InputRequestService), ponieważ dokładne nazwy klas/metod natywnego Dialog API
 * zmieniały się między kolejnymi snapshotami Paper 1.21.6 - 1.21.11 i mogą różnić się
 * w Twojej dokładnej wersji builda. Poniżej szkic (pseudo-kod zbliżony do realnego API),
 * który należy zweryfikować i dostosować względem aktualnego Javadoc:
 * https://jd.papermc.io/paper/1.21.11/io/papermc/paper/registry/data/dialog/package-summary.html
 *
 * Przykładowy szkic:
 *
 * Dialog dialog = Dialog.create(builder -> builder
 *     .empty()
 *     .base(DialogBase.builder(Component.text("Podaj szansę (%)"))
 *         .body(List.of(DialogBody.plainMessage(Component.text("Wpisz wartość liczbową."))))
 *         .inputs(List.of(
 *             DialogInput.text("value", Component.text("Szansa"))
 *                 .initial(String.valueOf(currentChance))
 *                 .build()
 *         ))
 *         .build())
 *     .type(DialogType.notice(
 *         ActionButton.builder(Component.text("Zapisz"))
 *             .action(DialogAction.customClick((response, audience) -> {
 *                 String raw = response.getText("value");
 *                 try {
 *                     double value = Double.parseDouble(raw);
 *                     onValue.accept(value);
 *                 } catch (NumberFormatException ignored) {
 *                 }
 *             }, ClickCallback.Options.builder().build()))
 *             .build()
 *     ))
 * );
 *
 * player.showDialog(dialog);
 *
 * Jeżeli chcesz przejść na natywne dialogi zamiast czatu, podmień wywołania
 * InputRequestService#requestText / #requestNumber w klasach z pakietu gui na wywołania
 * korzystające z powyższego API, po dostosowaniu nazw klas do Twojego builda Paper.
 */
public final class PaperNativeDialogInput {
    private PaperNativeDialogInput() {
    }
}
