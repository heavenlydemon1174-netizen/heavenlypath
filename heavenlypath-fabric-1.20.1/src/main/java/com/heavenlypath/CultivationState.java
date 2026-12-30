package com.heavenlypath;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Data kultivasi semua pemain, disimpan di world (tetap ada setelah mati). */
public class CultivationState extends PersistentState {
    public static class Data {
        public boolean awakened;
        public int realm, stage, qi;
    }
    private final Map<UUID, Data> players = new HashMap<>();

    public static Data get(ServerPlayerEntity player) {
        CultivationState state = of(player);
        return state.players.computeIfAbsent(player.getUuid(), id -> new Data());
    }

    public static CultivationState of(ServerPlayerEntity player) {
        return player.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(CultivationState::read, CultivationState::new, HeavenlyPath.ID);
    }

    private static CultivationState read(NbtCompound nbt) {
        CultivationState state = new CultivationState();
        for (String key : nbt.getKeys()) {
            NbtCompound c = nbt.getCompound(key);
            Data d = new Data();
            d.awakened = c.getBoolean("awakened");
            d.realm = c.getInt("realm");
            d.stage = c.getInt("stage");
            d.qi = c.getInt("qi");
            state.players.put(UUID.fromString(key), d);
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        players.forEach((id, d) -> {
            NbtCompound c = new NbtCompound();
            c.putBoolean("awakened", d.awakened);
            c.putInt("realm", d.realm);
            c.putInt("stage", d.stage);
            c.putInt("qi", d.qi);
            nbt.put(id.toString(), c);
        });
        return nbt;
    }
}
