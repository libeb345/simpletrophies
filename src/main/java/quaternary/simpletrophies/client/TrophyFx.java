package quaternary.simpletrophies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import quaternary.simpletrophies.common.etc.TrophyData;

/** Client-only particle helpers shared by the effect renderers. */
public final class TrophyFx {

    private TrophyFx() {
    }

    /**
     * Whether the crosshair is on this trophy. Hitting the block counts, and so does
     * a crosshair that passes through the item floating above it: the pedestal is
     * only six pixels tall, so a player looking at the trophy at eye height aims at
     * the item and never at the block under it, and a label that only appeared for
     * the pedestal would almost never show.
     */
    public static boolean isTargeted(BlockPos pos) {
        HitResult hit = Minecraft.getInstance().hitResult;
        if (hit instanceof BlockHitResult blockHit && blockHit.getBlockPos().equals(pos)) {
            return true;
        }
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera == null) {
            return false;
        }
        Vec3 eye = camera.getEyePosition();
        Vec3 look = camera.getViewVector(1.0F);
        Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        double along = center.subtract(eye).dot(look);
        if (along <= 0.0 || along > 6.0) {
            return false;
        }
        Vec3 closest = eye.add(look.scale(along));
        return closest.distanceTo(center) < 0.55;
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
                    level.addParticle(ParticleTypes.WHITE_ASH, px, py, pz, 0.0, 0.005, 0.0);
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

    /**
     * A copy of {@code stack} that carries the enchantment glint. 1.20.1 has no
     * glint override flag, so an empty enchantment entry is enough: the stack then
     * reports itself as enchanted (which is all the glint checks) without any
     * enchantment applying to it.
     */
    public static ItemStack glinted(ItemStack stack) {
        ItemStack copy = stack.copy();
        ListTag enchantments = new ListTag();
        enchantments.add(new CompoundTag());
        copy.getOrCreateTag().put("Enchantments", enchantments);
        return copy;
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
