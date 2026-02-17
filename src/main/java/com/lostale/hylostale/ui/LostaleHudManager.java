package com.lostale.hylostale.ui;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.HudComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.lostale.hylostale.HyLostale;
import com.lostale.hylostale.ui.system.UiQueue;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LostaleHudManager {

    private final LostaleHudService stats;

    private final Map<UUID, LostaleHud> hudMap = new ConcurrentHashMap<>();

    public LostaleHudManager(LostaleHudService stats) {
        this.stats = stats;
    }

    public void onPlayerReady(PlayerReadyEvent e) {
        Player p = e.getPlayer();
        PlayerRef ref = p.getPlayerRef();
        UUID id = p.getUuid();

        hideVanillaElements(e);

        LostaleHud lostaleHud = new LostaleHud(ref);
        hudMap.put(id, lostaleHud);
        p.getHudManager().setCustomHud(ref, lostaleHud);

        renderAll(id);
    }

    public void onPlayerDisconnect(PlayerDisconnectEvent e) {
        hudMap.remove(e.getPlayerRef().getUuid());
    }

    public void renderAll(UUID id) {
        LostaleHudService.RpgState st = stats.ensure(id);
        renderHealth(id, st);
        renderXp(id, st);
        renderStamina(id, st);
    }

    public void renderHealth(UUID id) {
        renderHealth(id, stats.ensure(id));
    }

    private void renderHealth(UUID id, LostaleHudService.RpgState st) {
        LostaleHud hud = hudMap.get(id);
        if (hud != null)
            UiQueue.post(() -> hud.updateHealthBar(st.hp(), st.maxHp()));
    }

    public void renderStamina(UUID id) {
        renderStamina(id, stats.ensure(id));
    }

    private void renderStamina(UUID id, LostaleHudService.RpgState st) {
        LostaleHud hud = hudMap.get(id);
        if (hud != null)
            UiQueue.post(() -> hud.updateStamina(st.sta(), st.maxSta()));
    }

    public void renderXp(UUID id) {
        renderXp(id, stats.ensure(id));
    }

    private void renderXp(UUID id, LostaleHudService.RpgState st) {
        LostaleHud hud = hudMap.get(id);
        if (hud != null)
            UiQueue.post(() -> hud.updateText(stats.formatXp(st)));
    }

    private void hideVanillaElements(PlayerReadyEvent e) {
        Player p = e.getPlayer();
        PlayerRef ref = p.getPlayerRef();

        // Désactiver HUD vanilla
        p.getHudManager().hideHudComponents(ref, HudComponent.Health, HudComponent.Stamina);
    }
}
