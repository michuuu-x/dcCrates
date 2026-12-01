package pl.dcplugins.crates.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Śledzi w pamięci czasy ostatnich otwarć skrzyń per gracz, do obsługi opcjonalnego
 * limitu otwierania (cooldown + maks. ilość otwarć w oknie czasowym). Dane nie są
 * trwałe (nie przetrwają restartu serwera) - to celowe uproszczenie, wystarczające
 * dla typowego zastosowania (ograniczenie "spamowania" otwierania).
 */
public class OpenLimitService {

    private final Map<String, Deque<Long>> openTimestamps = new HashMap<>();

    private String key(UUID playerId, String crateId) {
        return playerId + ":" + crateId;
    }

    /**
     * Sprawdza, czy gracz może teraz otworzyć skrzynię zgodnie z jej limitem.
     *
     * @return liczba sekund do odczekania, 0 jeśli można otworzyć od razu
     */
    public long secondsUntilNextOpen(UUID playerId, String crateId, int cooldownSeconds, int limitAmount) {
        if (cooldownSeconds <= 0) {
            return 0;
        }
        Deque<Long> timestamps = openTimestamps.computeIfAbsent(key(playerId, crateId), k -> new ArrayDeque<>());
        long now = System.currentTimeMillis();
        long windowMillis = cooldownSeconds * 1000L;

        while (!timestamps.isEmpty() && now - timestamps.peekFirst() >= windowMillis) {
            timestamps.pollFirst();
        }

        if (timestamps.size() < Math.max(1, limitAmount)) {
            return 0;
        }
        long oldest = timestamps.peekFirst();
        long remainingMillis = windowMillis - (now - oldest);
        return Math.max(1, remainingMillis / 1000);
    }

    public void recordOpen(UUID playerId, String crateId) {
        Deque<Long> timestamps = openTimestamps.computeIfAbsent(key(playerId, crateId), k -> new ArrayDeque<>());
        timestamps.addLast(System.currentTimeMillis());
    }
}
