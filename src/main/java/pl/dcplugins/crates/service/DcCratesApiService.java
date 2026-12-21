package pl.dcplugins.crates.service;

import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.api.DcCratesApi;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;

import java.util.Collection;
import java.util.List;

/** Implementacja {@link DcCratesApi} rejestrowana w ServicesManager - tylko deleguje do serwisów pluginu. */
public class DcCratesApiService implements DcCratesApi {

    private final CrateService crateService;
    private final KeysConfig keysConfig;
    private final KeyService keyService;
    private final KeyDeliveryService keyDelivery;
    private final RewardService rewardService;
    private final CratePreviewService previewService;

    public DcCratesApiService(CrateService crateService, KeysConfig keysConfig, KeyService keyService,
                              KeyDeliveryService keyDelivery, RewardService rewardService,
                              CratePreviewService previewService) {
        this.crateService = crateService;
        this.keysConfig = keysConfig;
        this.keyService = keyService;
        this.keyDelivery = keyDelivery;
        this.rewardService = rewardService;
        this.previewService = previewService;
    }

    @Override
    public Collection<Crate> getCrates() {
        return List.copyOf(crateService.getAll().values());
    }

    @Override
    public Crate getCrate(String id) {
        return id == null ? null : crateService.get(id.toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public Crate getCrateAt(Block block) {
        return crateService.getCrateAt(block);
    }

    @Override
    public int getKeys(OfflinePlayer player, String keyId) {
        CrateKey key = keysConfig.get(keyId);
        if (key == null) return 0;
        if (key.isVirtual()) return keyService.virtualKeys(player.getUniqueId(), keyId);
        Player online = player.getPlayer();
        return online == null ? 0 : keyService.countKeys(online, keyId);
    }

    @Override
    public boolean giveKeys(OfflinePlayer player, String keyId, int amount) {
        CrateKey key = keysConfig.get(keyId);
        if (key == null || amount <= 0) return false;
        keyDelivery.deliver(player, key, amount);
        return true;
    }

    @Override
    public int takeKeys(OfflinePlayer player, String keyId, int amount) {
        CrateKey key = keysConfig.get(keyId);
        return key == null || amount <= 0 ? 0 : keyDelivery.take(player, key, amount);
    }

    @Override
    public CrateReward roll(Player player, Crate crate) {
        return rewardService.roll(crate, player);
    }

    @Override
    public void openCrate(Player player, Crate crate) {
        previewService.openFree(player, crate);
    }
}
