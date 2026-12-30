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
        public int sect, rep, mission, progress;
        public int dao;
        public boolean thunder;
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
            d.sect = c.getInt("sect");
            d.rep = c.getInt("rep");
            d.mission = c.getInt("mission");
            d.progress = c.getInt("progress");
            d.dao = c.getInt("dao");
            d.thunder = c.getBoolean("thunder");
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
            c.putInt("sect", d.sect);
            c.putInt("rep", d.rep);
            c.putInt("mission", d.mission);
            c.putInt("progress", d.progress);
            c.putInt("dao", d.dao);
            c.putBoolean("thunder", d.thunder);
            nbt.put(id.toString(), c);
        });
        return nbt;
    }
}
