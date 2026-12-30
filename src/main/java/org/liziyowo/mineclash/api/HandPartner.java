package org.liziyowo.mineclash.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.*;

/**
 * Additive, optional hand/v1 capabilities on the existing cards/v1 mailbox.
 * Only JDK and Minecraft types cross the mod boundary. No foreign client or
 * server classes are resolved when this mod is used on its own.
 */
public final class HandPartner {
    private HandPartner() {}
    private static final Map<ResourceLocation, Entry> ENTRIES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Map<ResourceLocation, ResourceLocation>> ART = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Projection> PROJECTIONS = new ConcurrentHashMap<>();
    private static volatile List<ResourceLocation> starter = List.of();
    private static final ResourceLocation NORMAL = MineClash.prefix("normal");
    private static final ResourceLocation EVOLVED = MineClash.prefix("evolved");

    // Optional extension to hand/v1. The partner can reuse both the sub-tick pointer ray and
    // the collision solver without loading a MineClash class on its own. Each pair is
    // [formation center, desired unit feet], preserving the partner's original geometry.
    private static Map<String,Object> placement() {
        return Map.of("aim", (BiFunction<Player,Float,Vec3>) CardPlacement::aim,
                "ground",(BiFunction<LivingEntity,Vec3[],Vec3>) (unit,p) -> CardPlacement.ground(unit,p[0],p[1]),
                "air",(BiFunction<LivingEntity,Vec3[],Vec3>) (unit,p) -> CardPlacement.air(unit,p[0],p[1]));
    }

    public record Projection(BiFunction<Player, Float, Vec3> aim,
                             BiFunction<Player, Vec3, Function<List<LivingEntity>,List<Vec3>>> locate) {}

    public static Map<String,Object> capabilities() {
        return Map.of("placement/v2",placement(),
                "register", (Consumer<Map<String,?>>) HandPartner::register,
                "art", (Consumer<Map<ResourceLocation,ResourceLocation>>) HandPartner::icons,
                "starter", (Consumer<List<ResourceLocation>>) ids -> starter = List.copyOf(ids),
                "balance", (ToDoubleFunction<ServerPlayer>) CardCollection::elixir,
                "spend", (BiPredicate<ServerPlayer,Integer>) CardCollection::spendElixir,
                "refill", (Consumer<ServerPlayer>) p -> CardCollection.setElixir(p, CardCollection.ELIXIR_MAX),
                "progress", (Consumer<ServerPlayer>) org.liziyowo.mineclash.network.SyncHandStatePayload::refresh,
                "nativeLevel", (Consumer<ToIntBiFunction<ServerPlayer, ResourceLocation>>) fn -> nativeLevel = fn);
    }

    private static volatile ToIntBiFunction<ServerPlayer, ResourceLocation> nativeLevel;

    public static int nativeLevel(ServerPlayer player, ResourceLocation card, int fallback) {
        var fn = nativeLevel;
        return fn == null ? fallback : Math.max(fallback,fn.applyAsInt(player,card));
    }

    private static void icons(Map<ResourceLocation,ResourceLocation> supplied) {
        supplied.forEach((id, art) -> {
            String path = id.getPath();
            boolean evolved = path.endsWith("_evolution");
            ResourceLocation base = evolved ? id.withPath(path.substring(0,path.length()-10)) : id;
            ART.computeIfAbsent(base, k -> new ConcurrentHashMap<>()).put(evolved?EVOLVED:NORMAL, art);
        });
    }
    public static @Nullable ResourceLocation art(ResourceLocation id,boolean evolved) {
        var forms = ART.get(id);
        return forms == null ? null : forms.get(evolved?EVOLVED:NORMAL);
    }

    public record Entry(ResourceLocation id, CardDefinition definition, boolean spell, boolean projects,
                        double radius, double evolvedRadius, double run,
                        int skillCost, BiPredicate<ServerPlayer,CompoundTag> action,
                        Function<Player,Vec3> aim,
                        BiFunction<Player,List<LivingEntity>,List<Vec3>> locate,
                        ToIntFunction<ServerPlayer> level) {
        public int cost(boolean sneak) { return sneak && skillCost>0 ? skillCost : definition.elixirCost(); }
        public Vec3 target(Player p, float partial) {
            var v=PROJECTIONS.get(id);
            return v==null ? aim.apply(p) : v.aim.apply(p,partial);
        }

        public List<Vec3> seats(Player p, Vec3 at, List<LivingEntity> units) {
            var v=PROJECTIONS.get(id);
            return v==null ? locate.apply(p,units) : v.locate.apply(p,at).apply(units);
        }

        public boolean cast(ServerPlayer player,CardPlay play) {
            var args = new CompoundTag();
            args.putBoolean("Evolved",play.charged());
            if (play.mirror()) args.putString("Copy",play.face().toString());
            return action.test(player,args);
        }
    }

    private static CardDeploymentGroup group(ResourceLocation type,int count) {
        if (count==1) return CardDeploymentGroup.single(type);
        return new CardDeploymentGroup(type,count,CardFormation.LINE,1,2,LocalOffset.ZERO,List.of(),-1,
                Optional.empty(),Optional.empty());
    }
    @SuppressWarnings("unchecked")
    private static void register(Map<String,?> data) {
        CompoundTag spec=(CompoundTag)data.get("spec");
        ResourceLocation id=ResourceLocation.parse(spec.getString("id"));
        if (!Set.of("clashspell","royalespells").contains(id.getNamespace())) throw new IllegalArgumentException("Unknown hand provider");
        var unit=ResourceLocation.parse(spec.getString("unit"));
        var art=ResourceLocation.parse(spec.getString("art"));
        int count=spec.getInt("count"), cycles=spec.getInt("cycles");
        var rarity=MineClash.prefix(spec.getString("rarity"));
        Optional<CardEvolution> evolution=Optional.empty();
        if (cycles>0) {
            var evoType=ResourceLocation.parse(spec.getString("evo_unit"));
            var evoArt=ResourceLocation.parse(spec.getString("evo_art"));
            List<CardDeploymentGroup> deployment=spec.contains("twin") ?
                    List.of(group(evoType,count),group(ResourceLocation.parse(spec.getString("twin")),count))
                    : List.of(group(evoType,count));
            evolution=Optional.of(new CardEvolution(cycles,Optional.of(evoArt),Optional.of(deployment)));
        }
        List<CardDeploymentGroup> base=spec.contains("escort")?
                List.of(group(unit,count),group(ResourceLocation.parse(spec.getString("escort")),spec.getInt("escort_count")))
                : List.of(group(unit,count));
        var card=new CardDefinition(unit,rarity,Optional.of(art),spec.getInt("cost"),spec.getInt("cooldown"),
                0,base,evolution);
        var entry=new Entry(id,card,spec.getBoolean("spell"),spec.getBoolean("projects"),
                spec.getDouble("radius"),spec.getDouble("evo_radius"),spec.getDouble("run"),spec.getInt("skill"),
                (BiPredicate<ServerPlayer,CompoundTag>)data.get("cast"),(Function<Player,Vec3>)data.get("aim"),
                (BiFunction<Player,List<LivingEntity>,List<Vec3>>)data.get("place"),
                (ToIntFunction<ServerPlayer>)data.get("level"));
        if (data.get("aimAt") instanceof BiFunction<?,?,?> aim && data.get("placeAt") instanceof BiFunction<?,?,?> seats)
            PROJECTIONS.put(id,new Projection((BiFunction<Player,Float,Vec3>)aim,
                    (BiFunction<Player,Vec3,Function<List<LivingEntity>,List<Vec3>>>)seats));
        if (ENTRIES.putIfAbsent(id,entry)!=null)throw new IllegalArgumentException("Duplicate card "+id);
    }
    public static void include(Map<ResourceLocation,CardDefinition> loaded) {
        ENTRIES.forEach((id,e) -> {
            if (!loaded.containsKey(MineClash.prefix(id.getPath()))) loaded.putIfAbsent(id,e.definition);
        });
    }
    public static @Nullable Entry card(ResourceLocation id) { return id==null?null:ENTRIES.get(id); }
    public static boolean mirror(ResourceLocation id) { return card(id)!=null && id.getPath().equals("mirror"); }
    public static List<ResourceLocation> starter() { return starter; }
    public static boolean linked() { return !ENTRIES.isEmpty(); }
}
