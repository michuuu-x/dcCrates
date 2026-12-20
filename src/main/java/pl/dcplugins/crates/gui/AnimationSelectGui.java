package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Lista animacji jednego modelu ModelEngine (otwierana SHIFT + PPM na modelu w liście modeli).
 * Klik ustawia animację jako animację bezczynności skrzynki, prawy klik - jako animację otwarcia,
 * SHIFT + LPM wyłącza tę animację dla skrzynki (także domyślną z config.yml).
 * Animacje używane teraz przez skrzynkę są wyróżnione. Wygląd w menus/animation-select.yml.
 */
public class AnimationSelectGui extends AbstractListGui {

    private static final String MENU = "animation-select";

    private final GuiConfig guiConfig;
    private final String model;
    private final List<String> animations;
    private final String idleAnimation;
    private final String openAnimation;
    private final BiConsumer<String, Integer> onIdle;
    private final BiConsumer<String, Integer> onOpen;
    private final BiConsumer<String, Integer> onClear;
    private final Runnable onBack;

    /**
     * @param idleAnimation animacja bezczynności używana teraz przez skrzynkę (wyróżniona)
     * @param openAnimation animacja otwarcia używana teraz przez skrzynkę (wyróżniona)
     * @param onIdle        klik animacji - animacja bezczynności (animacja, strona listy)
     * @param onOpen        prawy klik animacji - animacja otwarcia (animacja, strona listy)
     * @param onClear       SHIFT + LPM - wyłącza tę animację dla skrzynki (animacja, strona listy)
     * @param onBack        powrót do listy modeli
     */
    public AnimationSelectGui(GuiConfig guiConfig, String model, List<String> animations, String idleAnimation,
                              String openAnimation, BiConsumer<String, Integer> onIdle, BiConsumer<String, Integer> onOpen,
                              BiConsumer<String, Integer> onClear, Runnable onBack, int page) {
        this.guiConfig = guiConfig;
        this.model = model;
        this.animations = animations;
        this.idleAnimation = idleAnimation;
        this.openAnimation = openAnimation;
        this.onIdle = onIdle;
        this.onOpen = onOpen;
        this.onClear = onClear;
        this.onBack = onBack;
        build(guiConfig, MENU, animations, page, Map.of("model", model));
    }

    @Override
    protected ItemStack entry(String animation) {
        boolean idle = animation.equals(idleAnimation);
        boolean open = animation.equals(openAnimation);
        String role = section.getString(idle && open ? "role-both" : idle ? "role-idle" : open ? "role-open" : "role-none", "");
        Map<String, String> placeholders = Map.of("animation", animation, "model", model, "role", role);
        return new ItemBuilder(material("entry-material", Material.PAPER))
                .name(section.getString("entry-name", "<animation>"), placeholders)
                .lore(lore("entry-lore", placeholders))
                .glow((idle || open) && section.getBoolean("selected-glow", true))
                .build();
    }

    @Override
    protected void onEntryClick(String animation, ClickType click, Player player) {
        if (click == ClickType.RIGHT) {
            onOpen.accept(animation, page);
        } else if (click == ClickType.LEFT) {
            onIdle.accept(animation, page);
        } else if (click == ClickType.SHIFT_LEFT) {
            onClear.accept(animation, page);
        }
    }

    @Override
    protected void openPage(Player player, int target) {
        player.openInventory(new AnimationSelectGui(guiConfig, model, animations, idleAnimation, openAnimation,
                onIdle, onOpen, onClear, onBack, target).getInventory());
    }

    @Override
    protected void onBack(Player player) {
        onBack.run();
    }
}
