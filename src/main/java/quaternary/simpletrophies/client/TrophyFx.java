package quaternary.simpletrophies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;
import quaternary.simpletrophies.common.etc.TrophyData;

/** Client-only particle helpers shared by the effect renderers. */
public final class TrophyFx {

    private TrophyFx() {
    }

    public static boolean isTargeted(BlockPos pos) {
        HitResult hit = Minecraft.getInstance().hitResult;
        return hit instanceof BlockHitResult blockHit && blockHit.getBlockPos().equals(pos);
    }

    public static Vector3f color(int rgb) {
        return new Vector3f(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
    }

    /** A small ring of coloured dust around the displayed item, for when the crosshair is on the trophy. */
    public static void hoverBurst(Level level, BlockPos pos, Vector3f color, RandomSource random) {
        for (int i = 0; i < 3; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = 0.28 + random.nextDouble() * 0.18;
            level.addParticle(new DustParticleOptions(color, 1.0F),
                    pos.getX() + 0.5 + Math.cos(angle) * radius,
                    pos.getY() + 0.75 + random.nextDouble() * 0.35,
                    pos.getZ() + 0.5 + Math.sin(angle) * radius,
                    Math.cos(angle) * 0.02, 0.02, Math.sin(angle) * 0.02);
        }
    }

    /**
     * The variant's own sparkle. Tuned for one call per client tick — the old
     * {@code animateTick} path only ran a couple of times per second, so these
     * probabilities are roughly forty times smaller than the original numbers.
     */
    public static void sparkle(Level level, BlockPos pos, TrophyData data, RandomSource random) {
        double px = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
        double py = pos.getY() + 0.55 + random.nextDouble() * 0.45;
        double pz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
        switch (data.variant()) {
            case CLASSIC -> {
                if (random.nextFloat() < 0.004F) {
                    level.addParticle(ParticleTypes.ENCHANT, px, py, pz, 0.0, 0.0, 0.0);
                }
            }
            case NEON -> {
                if (random.nextFloat() < 0.009F) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0.0, 0.01, 0.0);
                }
            }
            case GOLD -> {
                if (random.nextFloat() < 0.003F) {
                    level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.01, 0.0);
                }
            }
            case SILVER -> {
                if (random.nextFloat() < 0.003F) {
                    level.addParticle(ParticleTypes.WHITE_SMOKE, px, py, pz, 0.0, 0.005, 0.0);
                }
                if (random.nextFloat() < 0.002F) {
                    level.addParticle(ParticleTypes.FIREWORK, px, py, pz, 0.0, 0.0, 0.0);
                }
            }
            case OBSIDIAN -> {
                if (random.nextFloat() < 0.004F) {
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 0.0, 0.008, 0.0);
                }
                if (random.nextFloat() < 0.005F) {
                    level.addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0, 0.006, 0.0);
                }
            }
        }
    }

    /** Resolves {@code particle=minecraft:end_rod} style overrides, falling back to the built-in choice. */
    public static SimpleParticleType particle(String id, SimpleParticleType fallback) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return fallback;
        }
        return BuiltInRegistries.PARTICLE_TYPE.get(key) instanceof SimpleParticleType simple ? simple : fallback;
    }
}
