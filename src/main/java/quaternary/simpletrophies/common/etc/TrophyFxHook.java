package quaternary.simpletrophies.common.etc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import quaternary.simpletrophies.common.tile.TileSimpleTrophy;

/**
 * Seam between the block (common code) and the client-only effect pipeline.
 *
 * <p>A block entity ticker has to be handed out by the block, and only the client
 * has anything to do each tick, so the block asks this hook and the client wires
 * the real implementation up at startup. A dedicated server keeps the no-op,
 * which is what keeps client classes off its classpath.
 */
public final class TrophyFxHook {

    @FunctionalInterface
    public interface Ticker {
        void tick(Level level, BlockPos pos, TileSimpleTrophy trophy);
    }

    private static Ticker ticker = (level, pos, trophy) -> {
    };

    private TrophyFxHook() {
    }

    public static void setTicker(Ticker clientTicker) {
        ticker = clientTicker;
    }

    public static void tick(Level level, BlockPos pos, TileSimpleTrophy trophy) {
        ticker.tick(level, pos, trophy);
    }
}
