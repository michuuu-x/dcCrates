package pl.dcplugins.crates.service;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;

/**
 * Wiązanie skrzynki z blokiem, w który celuje gracz: zwykły blok, blok Nexo albo blok pod meblem Nexo.
 * Po powiązaniu od razu pojawia się hologram i model skrzynki.
 */
public class CrateBlockBinder {

    private final ConfigManager config;
    private final CrateService crateService;
    private final HologramManager holograms;
    private final CrateModelManager models;
    private final NexoHook nexo;

    public CrateBlockBinder(ConfigManager config, CrateService crateService, HologramManager holograms,
                            CrateModelManager models, NexoHook nexo) {
        this.config = config;
        this.crateService = crateService;
        this.holograms = holograms;
        this.models = models;
        this.nexo = nexo;
    }

    /** Blok, w który celuje gracz (mebel Nexo ma pierwszeństwo), albo {@code null}. */
    public @Nullable Block target(Player player) {
        int range = config.getBlockBindRange();
        Block furniture = nexo.targetedFurnitureBlock(player, range);
        if (furniture != null) return furniture;
        Block block = player.getTargetBlockExact(range);
        return block == null || block.getType().isAir() ? null : block;
    }

    /** Wiąże blok ze skrzynką; {@code false}, gdy blok już należy do skrzynki. */
    public boolean bind(Block block, Crate crate) {
        if (!crateService.bindBlock(block, crate.getId())) return false;
        CrateLocation location = new CrateLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), crate.getId());
        holograms.spawn(location);
        models.spawn(location);
        return true;
    }
}
