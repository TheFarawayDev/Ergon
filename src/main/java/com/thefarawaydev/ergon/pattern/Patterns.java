package com.thefarawaydev.ergon.pattern;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.thefarawaydev.ergon.Compat;
import com.thefarawaydev.ergon.Ergon;
import com.thefarawaydev.ergon.ErgonConfig;
import com.thefarawaydev.ergon.content.Compaction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Every core pattern, loaded from {@code data/<namespace>/ergon/patterns/<name>.json}.
 * <p>
 * Patterns whose product isn't installed are left out, so one file set covers any mix of mods. Matching waits until tags
 * are ready, because most modded materials are found by tag.
 */
public final class Patterns extends SimpleJsonResourceReloadListener {
    private static final List<String> STYLES = List.of("plain", "barred", "speckled", "ringed");
    private static Map<ResourceLocation, JsonElement> raw = Map.of();
    private static volatile Map<ResourceLocation, Pattern> all = Map.of();
    /** Called on the client whenever the list changes (used by the recipe viewer). */
    public static Runnable onChange = () -> {};

    public Patterns() {
        super(new Gson(), "ergon/patterns");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        raw = Map.copyOf(files);
    }

    public static Collection<Pattern> all() {
        return all.values();
    }

    @Nullable
    public static Pattern get(ResourceLocation id) {
        return all.get(id);
    }

    public static List<Pattern> childrenOf(ResourceLocation a, ResourceLocation b) {
        List<Pattern> out = new ArrayList<>();
        for (Pattern pattern : all.values()) if (pattern.madeFrom(a, b)) out.add(pattern);
        return out;
    }

    /** Matches the loaded JSON against installed items. Runs on the server once tags are ready. */
    public static void resolve() {
        Map<ResourceLocation, Pattern> found = new LinkedHashMap<>();
        Map<ResourceLocation, JsonObject> json = new LinkedHashMap<>();
        raw.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            try {
                JsonObject o = GsonHelper.convertToJsonObject(e.getValue(), "pattern");
                Pattern b = parse(e.getKey(), o);
                if (b != null) {
                    found.put(b.id(), b);
                    json.put(b.id(), o);
                }
            } catch (JsonParseException | IllegalArgumentException ex) {
                Ergon.LOG.error("Skipping broken pattern {}: {}", e.getKey(), ex.getMessage());
            }
        });
        Map<ResourceLocation, Pattern> linked = new LinkedHashMap<>();
        for (Pattern b : found.values()) linked.put(b.id(), link(b, json.get(b.id()), found));

        // A pattern is reachable when it can be crafted, or synthesized from reachable parents. Report the ones that aren't.
        List<ResourceLocation> reachable = new ArrayList<>(List.of(Pattern.BLANK));
        for (boolean grew = true; grew; ) {
            grew = false;
            for (Pattern b : linked.values()) {
                if (reachable.contains(b.id())) continue;
                if (!b.foundation().isEmpty() || b.parentA() != null && reachable.contains(b.parentA()) && reachable.contains(b.parentB()))
                    grew |= reachable.add(b.id());
            }
        }
        linked.keySet().stream().filter(k -> !reachable.contains(k)).forEach(k ->
                Ergon.LOG.warn("Pattern {} can't be obtained: none of its parent pairs or foundation items are available", k));

        List<Pattern> sorted = new ArrayList<>(linked.values());
        sorted.sort(Comparator.comparing((Pattern b) -> b.tier().level()).thenComparing(b -> !b.id().equals(Pattern.BLANK)).thenComparing(b -> b.id().toString()));
        install(sorted);
        Compaction.reset();
        Ergon.LOG.info("Ergon loaded {} patterns ({} not used because their items aren't installed)", linked.size(), raw.size() - linked.size());
    }

    private static void install(List<Pattern> list) {
        Map<ResourceLocation, Pattern> map = new LinkedHashMap<>();
        for (Pattern b : list) map.put(b.id(), b);
        all = map;
    }

    public static void write(FriendlyByteBuf buf, List<Pattern> list) {
        buf.writeVarInt(list.size());
        for (Pattern b : list) b.write(buf);
    }

    public static List<Pattern> read(FriendlyByteBuf buf) {
        List<Pattern> out = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) out.add(Pattern.read(buf));
        return out;
    }

    public static void receive(List<Pattern> list) {
        install(list);
        onChange.run();
    }

    @Nullable
    private static Pattern parse(ResourceLocation id, JsonObject o) {
        Product product = null;
        if (o.has("produces")) {
            product = product(o.get("produces"));
            if (product == null) return null;
        } else if (!id.equals(Pattern.PROTEAN) && !id.equals(Pattern.BLANK)) {
            throw new JsonParseException("missing \"produces\"");
        }
        int tier = GsonHelper.getAsInt(o, "tier");
        if (tier < 1 || tier > 5) throw new JsonParseException("\"tier\" must be 1 to 5");
        int style = STYLES.indexOf(GsonHelper.getAsString(o, "style", "plain"));
        if (style < 0) throw new JsonParseException("\"style\" must be one of " + STYLES);
        int ticks = GsonHelper.getAsInt(o, "ticks", new int[]{600, 900, 1200, 1800, 3600}[tier - 1]);
        List<Item> foundation = new ArrayList<>();
        if (o.has("foundation")) {
            JsonObject f = GsonHelper.getAsJsonObject(o, "foundation");
            if (f.has("tag")) foundation.addAll(Compat.itemsIn(loc(GsonHelper.getAsString(f, "tag"))));
            else {
                Item i = Compat.item(loc(GsonHelper.getAsString(f, "item")));
                if (i != null) foundation.add(i);
            }
        }
        return new Pattern(id, GsonHelper.getAsString(o, "name", null), Tier.of(tier), color(o, "primary"), color(o, "accent"), style,
                product, Math.max(1, ticks), null, null, GsonHelper.getAsFloat(o, "chance", 0.3F), foundation,
                product == null ? 0 : Math.max(0, GsonHelper.getAsInt(o, "condense", new int[]{2048, 1024, 512, 128, 32}[tier - 1])));
    }

    /** Fills in the first parent pair whose patterns both exist. */
    private static Pattern link(Pattern b, JsonObject o, Map<ResourceLocation, Pattern> found) {
        if (!o.has("parents")) return b;
        JsonArray pairs = GsonHelper.getAsJsonArray(o, "parents");
        if (pairs.size() == 2 && !pairs.get(0).isJsonArray()) {
            JsonArray one = new JsonArray();
            one.add(pairs);
            pairs = one;
        }
        for (JsonElement e : pairs) {
            JsonArray pair = e.getAsJsonArray();
            ResourceLocation x = loc(pair.get(0).getAsString()), y = loc(pair.get(1).getAsString());
            if (found.containsKey(x) && found.containsKey(y))
                return new Pattern(b.id(), b.literalName(), b.tier(), b.primary(), b.accent(), b.style(), b.product(), b.ticks(), x, y, b.chance(), b.foundation(), b.condense());
        }
        return b;
    }

    /** One product, or a list where the first installed one wins. */
    @Nullable
    private static Product product(JsonElement e) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) {
                Product p = product(x);
                if (p != null) return p;
            }
            return null;
        }
        JsonObject o = GsonHelper.convertToJsonObject(e, "produces");
        int count = Math.max(1, GsonHelper.getAsInt(o, "count", 1)), mb = Math.max(1, GsonHelper.getAsInt(o, "amount", 250));
        if (o.has("item")) {
            Item i = Compat.item(loc(GsonHelper.getAsString(o, "item")));
            return i == null || i == Items.AIR ? null : Product.item(i, count);
        }
        if (o.has("tag")) {
            Item i = preferred(Compat.itemsIn(loc(GsonHelper.getAsString(o, "tag"))), Compat::idOf);
            return i == null ? null : Product.item(i, count);
        }
        if (o.has("fluid")) {
            Fluid f = Compat.fluid(loc(GsonHelper.getAsString(o, "fluid")));
            return f == null ? null : Product.fluid(f, mb);
        }
        Fluid f = preferred(Compat.fluidsIn(loc(GsonHelper.getAsString(o, "fluid_tag"))), Compat::idOf);
        return f == null ? null : Product.fluid(f, mb);
    }

    @Nullable
    private static <T> T preferred(List<T> options, Function<T, ResourceLocation> id) {
        List<? extends String> order = ErgonConfig.PREFERRED_MODS.get();
        return options.stream().min(Comparator.comparingInt((T t) -> {
            int i = order.indexOf(id.apply(t).getNamespace());
            return i < 0 ? Integer.MAX_VALUE : i;
        }).thenComparing(t -> id.apply(t).toString())).orElse(null);
    }

    private static ResourceLocation loc(String s) {
        ResourceLocation id = ResourceLocation.tryParse(s);
        if (id == null) throw new JsonParseException("bad id \"" + s + "\"");
        return id;
    }

    private static int color(JsonObject o, String key) {
        return Integer.parseInt(GsonHelper.getAsString(o, key, "#FFFFFF").replace("#", ""), 16);
    }
}
