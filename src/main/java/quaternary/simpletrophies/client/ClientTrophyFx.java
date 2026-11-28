package quaternary.simpletrophies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import quaternary.simpletrophies.SimpleTrophiesConfig;
import quaternary.simpletrophies.client.fx.TrophyFxRegistry;
import quaternary.simpletrophies.common.etc.TrophyData;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/**
 * Per-tick effect work for placed trophies. The block hands its block entity
 * ticker over to {@code TrophyFxHook}, and this is what that hook runs on the
 * client: twenty emitter calls a second per trophy instead of the two or so a
 * second {@code animateTick} used to give us.
 */
public final class ClientTrophyFx {

    /** The trophy the crosshair is on, which is the one that gets a hover label. */
    private static BlockPos hovered;

    private ClientTrophyFx() {
    }

    /** The trophy the crosshair is on, or null when it is on none. */
    public static BlockPos hovered() {
        return hovered;
    }

    public static void tick(Level level, BlockPos pos, TileSimpleTrophy trophy) {
        if (!(level instanceof ClientLevel clientLevel)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean targeted = TrophyFx.isTargeted(pos);
        if (!minecraft.isPaused()) {
            // Focus ramps a quarter of the way per tick, so a trophy lights up when the
            // crosshair lands on it and settles back when it leaves. Kept running for
            // every trophy — the hover label fades on it too, not just the effects.
            float focus = Mth.clamp(trophy.focus() + (targeted ? 0.25F : -0.2F), 0.0F, 1.0F);
            trophy.setFocus(focus);
            if (targeted) {
                hovered = pos.immutable();
            } else if (pos.equals(hovered)) {
                hovered = null;
            }
        }
        TrophyData data = trophy.data();
        if (data.effects().isEmpty() || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        double range = SimpleTrophiesConfig.effectRange();
        if (minecraft.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > range * range) {
            return;
        }
        long tick = level.getGameTime();
        TrophyFxRegistry.emit(clientLevel, pos, data, tick, trophy.focus());
        if (tick % 3 == 0 && targeted) {
            Vector3f color = TrophyFx.color(data.color());
            TrophyFx.hoverBurst(clientLevel, pos, color, clientLevel.random);
        }
    }
}
