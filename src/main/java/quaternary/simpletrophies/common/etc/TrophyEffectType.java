package quaternary.simpletrophies.common.etc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A data driven effect: what a pack author writes under
 * {@code data/<pack>/trophy_effect/<name>.json}, referenced from a trophy as
 * {@code @namespace:name}.
 *
 * <p>Two lists, so a definition never needs code: {@code particles} describes
 * emitters (shape, count, radius, speed, colour) and {@code glow} describes the
 * additive geometry layers. Everything is optional; an empty file is a no-op.
 *
 * <p>The definitions are plain resources rather than a datapack registry, read by
 * {@link TrophyDataReload} on both sides, so the same files the server validates
 * are the ones the client renders and neither side needs a sync step.
 */
public record TrophyEffectType(List<ParticleLayer> particles, List<GlowLayer> glow, int light) {

    /** Folder the definitions are read from: {@code data/<pack>/trophy_effect/<name>.json}. */
    public static final String FOLDER = "trophy_effect";

    public static final Codec<TrophyEffectType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ParticleLayer.CODEC.listOf().optionalFieldOf("particles", List.of())
                    .forGetter(TrophyEffectType::particles),
            GlowLayer.CODEC.listOf().optionalFieldOf("glow", List.of()).forGetter(TrophyEffectType::glow),
            Codec.intRange(0, 15).optionalFieldOf("light", 0).forGetter(TrophyEffectType::light)
    ).apply(instance, TrophyEffectType::new));

    private static Map<ResourceLocation, TrophyEffectType> loaded = Map.of();

    public static void setAll(Map<ResourceLocation, TrophyEffectType> definitions) {
        loaded = Map.copyOf(definitions);
    }

    public static Optional<TrophyEffectType> get(ResourceLocation id) {
        return Optional.ofNullable(loaded.get(id));
    }

    public static java.util.Set<ResourceLocation> keys() {
        return loaded.keySet();
    }

    public static String available() {
        StringBuilder out = new StringBuilder();
        loaded.keySet().stream().sorted().forEach(id -> out.append(out.length() == 0 ? "" : ", ").append(id));
        return out.toString();
    }

    /** Block light can only come from the block state, so a definition only says whether to light up. */
    public static boolean isLit(TrophyData data) {
        if (data.hasEffect(TrophyEffect.LIGHT)) {
            return true;
        }
        for (FxSpec spec : data.effects()) {
            TrophyEffectType type = loaded.get(spec.id());
            if (type != null && type.light() > 0) {
                return true;
            }
        }
        return false;
    }

    public enum Shape implements StringRepresentable {
        /** Slow helix climbing the trophy. */
        SPIRAL("spiral"),
        /** Fast ring orbiting at a fixed height. */
        RING("ring"),
        /** Particles climbing inside the trophy's column. */
        COLUMN("column"),
        /** Random scatter in the trophy's bounding box. */
        SCATTER("scatter");

        public static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

        private final String name;

        Shape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public enum GlowShape implements StringRepresentable {
        RING("ring"),
        DISC("disc"),
        COLUMN("column");

        public static final Codec<GlowShape> CODEC = StringRepresentable.fromEnum(GlowShape::values);

        private final String name;

        GlowShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** One particle emitter. {@code height} is the rise for spirals and columns, the altitude for rings. */
    public record ParticleLayer(ResourceLocation particle, Shape shape, int count, float radius, float height,
                                float speed, float size, String color, int interval) {

        public static final Codec<ParticleLayer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("particle", ResourceLocation.withDefaultNamespace("end_rod"))
                        .forGetter(ParticleLayer::particle),
                Shape.CODEC.optionalFieldOf("shape", Shape.SPIRAL).forGetter(ParticleLayer::shape),
                Codec.intRange(1, 32).optionalFieldOf("count", 3).forGetter(ParticleLayer::count),
                Codec.FLOAT.optionalFieldOf("radius", 0.42F).forGetter(ParticleLayer::radius),
                Codec.FLOAT.optionalFieldOf("height", 0.75F).forGetter(ParticleLayer::height),
                Codec.FLOAT.optionalFieldOf("speed", 1.0F).forGetter(ParticleLayer::speed),
                Codec.FLOAT.optionalFieldOf("size", 1.0F).forGetter(ParticleLayer::size),
                Codec.STRING.optionalFieldOf("color", "").forGetter(ParticleLayer::color),
                Codec.intRange(1, 40).optionalFieldOf("interval", 2).forGetter(ParticleLayer::interval)
        ).apply(instance, ParticleLayer::new));
    }

    /**
     * One additive geometry layer. {@code thickness} is the half width of a ring's
     * bright band, {@code arcs} splits it into that many lit arcs with gaps (which
     * is also what makes {@code spin} visible), and {@code billboard} turns the
     * ring towards the camera instead of laying it flat.
     */
    public record GlowLayer(GlowShape shape, float radius, float thickness, float height, float y, float alpha,
                            float spin, boolean billboard, String color, int segments, int arcs) {

        public static final Codec<GlowLayer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlowShape.CODEC.optionalFieldOf("shape", GlowShape.RING).forGetter(GlowLayer::shape),
                Codec.FLOAT.optionalFieldOf("radius", 0.5F).forGetter(GlowLayer::radius),
                Codec.floatRange(0.0F, 2.0F).optionalFieldOf("thickness", 0.08F).forGetter(GlowLayer::thickness),
                Codec.FLOAT.optionalFieldOf("height", 1.5F).forGetter(GlowLayer::height),
                Codec.FLOAT.optionalFieldOf("y", 0.42F).forGetter(GlowLayer::y),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("alpha", 0.5F).forGetter(GlowLayer::alpha),
                Codec.FLOAT.optionalFieldOf("spin", 6.0F).forGetter(GlowLayer::spin),
                Codec.BOOL.optionalFieldOf("billboard", false).forGetter(GlowLayer::billboard),
                Codec.STRING.optionalFieldOf("color", "").forGetter(GlowLayer::color),
                Codec.intRange(8, 96).optionalFieldOf("segments", 40).forGetter(GlowLayer::segments),
                Codec.intRange(1, 12).optionalFieldOf("arcs", 1).forGetter(GlowLayer::arcs)
        ).apply(instance, GlowLayer::new));
    }
}
