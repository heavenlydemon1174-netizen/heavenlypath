package com.heavenlypath;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class Sects {
    public static final String[] NAMES = {"Belum bergabung", "Sekte Pedang Langit", "Sekte Vajra", "Sekte Pil Surgawi"};
    public static final String[] BONUS = {"", "Tebasan Pedang +30%", "Telapak Qi +30%", "Qi dari pil +50%"};
    public static final String[] RANKS = {"Murid Luar", "Murid Dalam", "Murid Inti", "Tetua"};
    public static final String[] MISSIONS = {"Tidak ada misi", "Bunuh 10 monster", "Bunuh 1 Spirit Beast", "Serahkan 8 Batu Spiritual"};
    public static final int[] GOALS = {0, 10, 1, 8};
    private static final int[] REWARD = {0, 30, 50, 25};

    public static int rank(int rep) {
        return rep >= 700 ? 3 : rep >= 300 ? 2 : rep >= 100 ? 1 : 0;
    }

    private static void say(ServerPlayerEntity p, String msg) {
        p.sendMessage(Text.literal(msg).formatted(Formatting.GREEN), false);
    }

    /** 1-3 = gabung sekte, 11-13 = ambil misi, 20 = serahkan batu. */
    public static void action(ServerPlayerEntity p, int action) {
        CultivationState.Data d = CultivationState.get(p);
        if (action >= 1 && action <= 3) {
            if (d.sect != 0) return;
            if (!d.awakened || d.realm < 1) {
                say(p, "Capai Qi Gathering dulu untuk diterima di sekte.");
                return;
            }
            d.sect = action;
            say(p, "Kamu diterima di " + NAMES[action] + "!");
        } else if (action >= 11 && action <= 13) {
            if (d.sect == 0 || d.mission != 0) return;
            d.mission = action - 10;
            d.progress = 0;
            say(p, "Misi diterima: " + MISSIONS[d.mission]);
        } else if (action == 20 && d.mission == 3) {
            if (p.getInventory().count(ModContent.SPIRIT_STONE) < GOALS[3]) {
                say(p, "Batu Spiritual belum cukup.");
                return;
            }
            int left = GOALS[3];
            for (int i = 0; i < p.getInventory().size() && left > 0; i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (!s.isOf(ModContent.SPIRIT_STONE)) continue;
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
            complete(p, d);
        } else {
            return;
        }
        CultivationState.of(p).markDirty();
        Cultivation.sync(p);
    }

    public static void onKill(ServerPlayerEntity p, boolean spiritBeast) {
        CultivationState.Data d = CultivationState.get(p);
        if (d.mission != 1 && !(d.mission == 2 && spiritBeast)) return;
        if (++d.progress >= GOALS[d.mission]) complete(p, d);
        CultivationState.of(p).markDirty();
        Cultivation.sync(p);
    }

    private static void complete(ServerPlayerEntity p, CultivationState.Data d) {
        int before = rank(d.rep);
        d.rep += REWARD[d.mission];
        say(p, "Misi selesai! Reputasi +" + REWARD[d.mission]);
        Item reward = d.mission == 2 ? ModContent.BREAKTHROUGH_PILL : ModContent.QI_PILL;
        p.getInventory().offerOrDrop(new ItemStack(reward, 1 + rank(d.rep)));
        d.mission = 0;
        d.progress = 0;
        if (rank(d.rep) > before) say(p, "Pangkatmu naik menjadi " + RANKS[rank(d.rep)] + "!");
    }
    private Sects() {}
}
