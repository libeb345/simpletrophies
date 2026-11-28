package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import quaternary.simpletrophies.common.etc.FxSpec;
import quaternary.simpletrophies.common.etc.TrophyData;

/**
 * One effect implementation. {@link #emit} runs once per client tick on the block
 * entity ticker (twenty times a second, unlike the sparse {@code animateTick}
 * hook it replaced); {@link #render} runs every frame from the block entity
 * renderer and is where geometry goes.
 */
public interface TrophyFxRenderer {

    default void emit(ClientLevel level, BlockPos pos, TrophyData data, FxSpec spec, long tick, float focus) {
    }

    default void render(PoseStack pose, MultiBufferSource buffer, ClientLevel level, BlockPos pos,
            TrophyData data, FxSpec spec, float time, float focus, int packedLight) {
    }
}
