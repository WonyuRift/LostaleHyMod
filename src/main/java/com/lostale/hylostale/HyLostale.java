package com.lostale.hylostale;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.lostale.hylostale.commands.RpgCommand;
import com.lostale.hylostale.ecs.damage.DamageFilterSystem;
import com.lostale.hylostale.ecs.stamina.StaminaFilterSystem;
import com.lostale.hylostale.ecs.stamina.StaminaVanillaCancelSystem;
import com.lostale.hylostale.store.PersistantRpgStore;
import com.lostale.hylostale.ui.LostaleHudManager;
import com.lostale.hylostale.ui.LostaleHudService;
import com.lostale.hylostale.ui.system.UiDrainTickSystem;

import javax.annotation.Nonnull;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;

public final class HyLostale extends JavaPlugin {

    private PersistantRpgStore store;
    private LostaleHudService exp;
    private LostaleHudManager ready;
    private Timer timer;
    public static HytaleLogger LOG;
    private Map<String, Float> staminaMap;

    public HyLostale(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        Path worldDir = resolveWorldDir();
        store = new PersistantRpgStore(worldDir);
        store.load();
        LOG = getLogger();
        staminaMap = new HashMap<>();

        exp = new LostaleHudService(store);
        ready = new LostaleHudManager(exp);

        getEventRegistry().registerGlobal(PlayerReadyEvent.class, ready::onPlayerReady);
        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, ready::onPlayerDisconnect);
        getCommandRegistry().registerCommand(new RpgCommand(exp, ready));

        getEntityStoreRegistry().registerSystem(new StaminaVanillaCancelSystem(staminaMap));
        getEntityStoreRegistry().registerSystem(new DamageFilterSystem(exp, ready));
        getEntityStoreRegistry().registerSystem(new StaminaFilterSystem(exp, ready));
        getEntityStoreRegistry().registerSystem(new UiDrainTickSystem());

        timer = new java.util.Timer(true);
        timer.scheduleAtFixedRate(new java.util.TimerTask() {
            @Override public void run() {
                if (store != null) store.flushIfDirty();
            }
        }, 5000L, 5000L);

        getEventRegistry().register(PlayerDisconnectEvent.class, event -> {
                    PlayerRef player = event.getPlayerRef();
                    this.staminaMap.remove(player.getUuid().toString());
                });
    }


    @Override
    protected void shutdown() {
        if (timer != null) timer.cancel();
        if (store != null) store.save(); // dernier flush forcé
    }


    private Path resolveWorldDir() {
        return getDataDirectory().toAbsolutePath();
    }
}
