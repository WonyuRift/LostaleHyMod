package com.lostale.hylostale.ecs.stamina;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.stamina.SprintStaminaRegenDelay;
import com.hypixel.hytale.server.core.modules.entity.stamina.StaminaModule;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.lostale.hylostale.ui.LostaleHudManager;
import com.lostale.hylostale.ui.LostaleHudService;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import javax.annotation.Nonnull;
import java.util.UUID;

public class StaminaFilterSystem extends EntityTickingSystem<EntityStore> {

    private final LostaleHudService stats;
    private final LostaleHudManager huds;
    private final Query<EntityStore> query;

    public StaminaFilterSystem(LostaleHudService stats, LostaleHudManager huds) {
        this.stats = stats;
        this.huds = huds;
        this.query = Query.and(Player.getComponentType(), MovementStatesComponent.getComponentType(), EntityStatMap.getComponentType());
    }

    @Override
    public @Nonnull Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public void tick(float v, int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store, @NonNullDecl CommandBuffer<EntityStore> commandBuffer) {
        MovementStatesComponent statesComponent = chunk.getComponent(index, MovementStatesComponent.getComponentType());
        if (statesComponent == null) return;
        MovementStates states = statesComponent.getMovementStates();
        if (states == null) return;

        StaminaModule staminaModule = StaminaModule.get();
        SprintStaminaRegenDelay regenDelay = store.getResource(staminaModule.getSprintRegenDelayResourceType());
        Player player = chunk.getComponent(index, Player.getComponentType());
        if (player == null) return;
        PlayerRef ref = player.getPlayerRef();
        UUID id = player.getUuid();
        int amount = (int) Math.ceil(0.01f);

        LostaleHudService.RpgState st2 = stats.decrease(id, amount);
        huds.renderStamina(id);

        if (stats.isTire(st2) && !states.sprinting && !states.swimJumping) {
            // mort RPG minimal: remet full hp + update HUD (à remplacer par respawn/teleport custom)
            stats.regen(id, ++amount);
            huds.renderStamina(id);
        }
    }
}
