package org.liziyowo.mineclash;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.damagesource.DamageSource;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardCollection;
import org.liziyowo.mineclash.card.CardDeploymentState;
import org.liziyowo.mineclash.card.CardDeploymentGroup;
import org.liziyowo.mineclash.card.CardDefinitions;
import org.liziyowo.mineclash.card.CardDeckRules;
import org.liziyowo.mineclash.card.CardDeckEditing;
import org.liziyowo.mineclash.card.CardEvolution;
import org.liziyowo.mineclash.card.CardFormation;
import org.liziyowo.mineclash.card.CardProfile;
import org.liziyowo.mineclash.card.CardRarityDefinition;
import org.liziyowo.mineclash.card.CardSlotType;
import org.liziyowo.mineclash.card.LocalOffset;
import org.liziyowo.mineclash.card.CardPlacement;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinition;
import org.liziyowo.mineclash.entity.health.HealthLayers;

import java.util.List;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/** 在项目根运行 ./gradlew check。失败时直接给出违反的规则。 */
public final class RegressionChecks {
    private static int checked;

    public static void main(String[] args) {
        levels();
        absorb();
        cards();
        deployments();
        deckRules();
        deckEditing();
        deploymentState();
        profiles();
        bundledCards();
        bundledDeploySounds();
        bundledFrames();
        checked += org.liziyowo.mineclash.client.card.HandLayoutChecks.run();
        System.out.println("MineClash regression checks passed: " + checked);
    }

    private static void profiles() {
        var barbarian = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mineclash", "barbarian");
        CardProfile profile = new CardProfile().withUnlocked(barbarian).withDeck(List.of(barbarian))
                .withElixir(4.5D).withEvolutionCycles(Map.of(barbarian, 1));
        var json = CardProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).result().orElseThrow();
        CardProfile decoded = CardProfile.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow();
        check(decoded.unlocked().contains(barbarian), "profile unlock persists");
        var squad = barbarian.withPath("barbarians");
        var elite = barbarian.withPath("elite_barbarian");
        var musket = barbarian.withPath("elite_musketeer");
        var skeleton = barbarian.withPath("skeleton");
        var ids = List.of(squad,elite.withPath("elite_barbarians"),
                musket.withPath("three_musketeers"),skeleton.withPath("skeletons"));
        var old = decoded.withDeck(List.of(barbarian,elite,squad,musket,skeleton))
                .withEvolutionCycles(Map.of(barbarian,2,squad,1));
        var migrated = old.resolveRenames(ids::contains);
        check(migrated.deck().equals(ids), "card aliases preserve order and merge duplicate slots");
        check(migrated.unlocked().contains(squad) && !migrated.unlocked().contains(barbarian), "renamed unlock");
        check(migrated.evolutionCycles(squad)==2 && migrated.evolutionCycles(barbarian)==0, "alias cycle maximum");
        check(migrated.elixir()==4.5 && migrated.deckInitialized(), "balance and initialization flag retained");
        check(migrated.resolveRenames(ids::contains)==migrated, "idempotent card migration");
        check(old.resolveRenames(id -> true)==old, "data pack definition takes precedence");
        check(decoded.deck().equals(List.of(barbarian)), "profile deck persists");
        check(decoded.deckInitialized(), "profile deck initialized");
        check(Math.abs(decoded.elixir() - 4.5D) < 1.0E-9D, "profile elixir persists");
        check(decoded.evolutionCycles(barbarian) == 1, "profile evolution cycles persist");
        check(profile.withElixir(99.0D).elixir() == CardCollection.ELIXIR_MAX, "elixir capped at max");
    }

    private static void bundledCards() {
        Path directory = Path.of("src/main/resources/data/mineclash/clash_card");
        List<Path> files;
        try (Stream<Path> stream = Files.list(directory)) {
            files = stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (java.io.IOException e) {
            check(false, "bundled card directory: " + e);
            return;
        }
        check(!files.isEmpty(), "bundled card files exist");
        for (Path file : files) {
            try {
                CardDefinition definition = CardDefinition.CODEC.parse(JsonOps.INSTANCE,
                        JsonParser.parseString(Files.readString(file))).result().orElseThrow();
                check(definition.cooldownTicks() == CardDefinition.DEFAULT_COOLDOWN_TICKS,
                        "bundled card cooldown " + file.getFileName());
                if (definition.unit().getPath().equals("mega_knight")) {
                    check(definition.evolution().map(evolution -> evolution.cycles() == 1).orElse(false),
                            "bundled mega knight evolution");
                }
                if (definition.unit().getPath().equals("skeleton")) {
                    check(definition.evolution().flatMap(CardEvolution::deploy)
                                    .map(groups -> groups.size() == 1 && groups.get(0).count() == 4)
                                    .orElse(false),
                            "bundled skeleton evolution deploy");
                }
            } catch (java.io.IOException e) {
                check(false, "bundled card read " + file.getFileName() + ": " + e);
            } catch (RuntimeException e) {
                check(false, "bundled card parse " + file.getFileName() + ": " + e);
            }
        }
    }

    private static void bundledDeploySounds() {
        JsonObject sounds;
        try {
            sounds = JsonParser.parseString(Files.readString(Path.of(
                    "src/generated/resources/assets/mineclash/sounds.json"))).getAsJsonObject();
        } catch (java.io.IOException e) {
            check(false, "bundled sounds.json read: " + e);
            return;
        } catch (RuntimeException e) {
            check(false, "bundled sounds.json parse: " + e);
            return;
        }
        Path directory = Path.of("src/main/resources/data/mineclash/clash_card");
        List<Path> files;
        try (Stream<Path> stream = Files.list(directory)) {
            files = stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (java.io.IOException e) {
            check(false, "bundled deploy sound card directory: " + e);
            return;
        }
        for (Path file : files) {
            try {
                CardDefinition definition = CardDefinition.CODEC.parse(JsonOps.INSTANCE,
                        JsonParser.parseString(Files.readString(file))).result().orElseThrow();
                checkDeploySoundGroups(definition.deployment(),
                        "bundled deploy sound " + file.getFileName(), sounds);
                definition.evolution().flatMap(CardEvolution::deploy).ifPresent(groups ->
                        checkDeploySoundGroups(groups,
                                "bundled evolved deploy sound " + file.getFileName(), sounds));
            } catch (java.io.IOException e) {
                check(false, "bundled deploy sound read " + file.getFileName() + ": " + e);
            } catch (RuntimeException e) {
                check(false, "bundled deploy sound parse " + file.getFileName() + ": " + e);
            }
        }
    }

    private static void checkDeploySoundGroups(List<CardDeploymentGroup> groups, String rule,
                                               JsonObject sounds) {
        boolean configured = false;
        for (CardDeploymentGroup group : groups) {
            if (group.sound().isPresent()) {
                configured = true;
                checkDeploySoundEvent(group.sound().get(), rule + " start", sounds);
            }
            group.endSound().ifPresent(sound -> checkDeploySoundEvent(sound, rule + " tail", sounds));
        }
        check(configured, rule + " configured");
    }

    private static void checkDeploySoundEvent(net.minecraft.resources.ResourceLocation soundId,
                                             String rule, JsonObject sounds) {
        check(soundId.getNamespace().equals(MineClash.MODID), rule + " namespace");
        check(sounds.has(soundId.getPath()), rule + " event exists");
        if (!sounds.has(soundId.getPath())) return;
        var files = sounds.getAsJsonObject(soundId.getPath()).getAsJsonArray("sounds");
        check(files != null && files.size() > 0, rule + " event has files");
        if (files == null) return;
        if (soundId.getPath().equals("card.ice_spirit.deploy")
                || soundId.getPath().equals("card.ice_spirit.evolved_deploy")) {
            check(files.size() == 2, rule + " has all variants");
        }
        for (var element : files) {
            var soundFile = net.minecraft.resources.ResourceLocation.parse(element.getAsString());
            check(soundFile.getNamespace().equals(MineClash.MODID), rule + " file namespace");
            Path path = Path.of("src/main/resources/assets/mineclash/sounds")
                    .resolve(soundFile.getPath() + ".ogg");
            check(Files.isRegularFile(path), rule + " file exists " + soundFile);
        }
    }

    private static void bundledFrames() {
        Path directory = Path.of("src/main/resources/data/mineclash/clash_rarity");
        List<Path> files;
        try (Stream<Path> stream = Files.list(directory)) {
            files = stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (java.io.IOException e) {
            check(false, "bundled rarity directory: " + e);
            return;
        }
        check(!files.isEmpty(), "bundled rarity files exist");
        for (Path file : files) {
            try {
                CardRarityDefinition rarity = CardRarityDefinition.CODEC.parse(JsonOps.INSTANCE,
                        JsonParser.parseString(Files.readString(file))).result().orElseThrow();
                checkFrameTexture(rarity.frame(), "rarity frame " + file.getFileName());
                rarity.evolvedFrame().ifPresent(id ->
                        checkFrameTexture(id, "rarity evolved frame " + file.getFileName()));
                rarity.heroicFrame().ifPresent(id ->
                        checkFrameTexture(id, "rarity heroic frame " + file.getFileName()));
            } catch (java.io.IOException e) {
                check(false, "bundled rarity read " + file.getFileName() + ": " + e);
            } catch (RuntimeException e) {
                check(false, "bundled rarity parse " + file.getFileName() + ": " + e);
            }
        }
    }

    private static void checkFrameTexture(net.minecraft.resources.ResourceLocation texture, String rule) {
        Path path = Path.of("src/main/resources/assets")
                .resolve(texture.getNamespace()).resolve(texture.getPath());
        try {
            check(Files.isRegularFile(path) && Files.size(path) > 1000L, rule + " exists");
            try (var input = Files.newInputStream(path)) {
                byte[] header = input.readNBytes(8);
                check(header.length == 8
                                && header[0] == (byte) 0x89 && header[1] == (byte) 'P'
                                && header[2] == (byte) 'N' && header[3] == (byte) 'G'
                                && header[4] == 0x0D && header[5] == 0x0A
                                && header[6] == 0x1A && header[7] == 0x0A,
                        rule + " is png");
            }
        } catch (java.io.IOException e) {
            check(false, rule + " read: " + e);
        }
    }

    private static void deckRules() {
        check(CardDeckRules.slotType(0, 9, 1, 1, 1) == CardSlotType.EVOLUTION, "first slot is evolution");
        check(CardDeckRules.slotType(1, 9, 1, 1, 1) == CardSlotType.WILD, "second slot is wild");
        check(CardDeckRules.slotType(2, 9, 1, 1, 1) == CardSlotType.HERO, "third slot is hero");
        check(CardDeckRules.slotType(3, 9, 1, 1, 1) == CardSlotType.NORMAL, "fourth slot is normal");
        check(CardDeckRules.slotType(2, 9, 2, 1, 1) == CardSlotType.WILD,
                "extra evolution slots push wild slot");
        check(CardDeckRules.slotType(3, 9, 2, 1, 1) == CardSlotType.HERO,
                "extra evolution slots push hero slot");
        check(CardSlotType.EVOLUTION.evolutionCapable() && CardSlotType.WILD.evolutionCapable()
                        && !CardSlotType.HERO.evolutionCapable() && !CardSlotType.NORMAL.evolutionCapable(),
                "evolution slot capabilities");
        check(CardDeckRules.slotType(-1, 9, 1, 1, 1) == CardSlotType.NORMAL, "invalid slot is normal");
    }

    private static void deckEditing() {
        var a = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mineclash", "a");
        var b = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mineclash", "b");
        var c = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mineclash", "c");
        List<net.minecraft.resources.ResourceLocation> deck = List.of(a, b);
        check(CardDeckEditing.toggle(deck, c, 9).equals(List.of(a, b, c)),
                "deck toggle appends a new card");
        check(CardDeckEditing.toggle(deck, a, 9).equals(List.of(b)),
                "deck toggle removes a card already in deck");
        check(CardDeckEditing.toggle(List.of(a, b), c, 2) == null,
                "deck toggle rejects full deck");
        check(CardDeckEditing.place(deck, 0, c, 9).equals(List.of(c, b)),
                "deck place replaces selected slot");
        check(CardDeckEditing.place(deck, 1, a, 9).equals(List.of(b, a)),
                "deck place swaps existing cards");
        check(CardDeckEditing.place(deck, 2, c, 9).equals(List.of(a, b, c)),
                "deck place appends to empty tail slot");
        check(CardDeckEditing.place(deck, 2, a, 9).equals(List.of(b, a)),
                "deck place moves existing card to tail");
        check(CardDeckEditing.place(deck, 0, a, 9).equals(deck),
                "deck place keeps card already in slot");
        check(CardDeckEditing.place(deck, 3, c, 9) == null,
                "deck place rejects unreachable slot");
        check(CardDeckEditing.removeAt(deck, 0).equals(List.of(b)),
                "deck remove drops selected slot");
    }

    private static void deploymentState() {
        CardDeploymentState state = new CardDeploymentState(100L, 20);
        check(state.activeAt(100L) && state.activeAt(119L) && !state.activeAt(120L),
                "deployment state active window");
        close(state.progressAt(110L, 0.0F), 0.5D, "deployment progress midpoint");
        close(state.progressAt(90L, 0.0F), 0.0D, "deployment progress clamps before start");
        close(state.progressAt(140L, 0.0F), 1.0D, "deployment progress clamps after end");
        check(!CardDeploymentState.NONE.activeAt(0L), "empty deployment state is inactive");
        var json = CardDeploymentState.CODEC.encodeStart(JsonOps.INSTANCE, state).result().orElseThrow();
        CardDeploymentState decoded = CardDeploymentState.CODEC.parse(JsonOps.INSTANCE, json)
                .result().orElseThrow();
        check(decoded.equals(state), "deployment state persists");
    }

    private static void deployments() {
        Vec3 pointer=new Vec3(-.375,70.5,2.78125);
        for (float heading:new float[]{0,37.75f,90,-90,180,-179.88f}) {
            Vec3 original=CardPlacement.horizontal(pointer,heading,LocalOffset.ZERO);
            check(original.equals(pointer),"card center preserves hit fractions, including negative coordinates");
            var offset=new LocalOffset(1.25f,-.75f);
            var first=CardPlacement.horizontal(pointer,heading,offset);
            var last=CardPlacement.horizontal(pointer.add(.028,0,-.013),heading,offset);
            close(last.x-first.x,.028,"fractional drag x");
            close(last.z-first.z,-.013,"fractional drag z");
            close(first.y,70.5,"fractional height");
            close(first.distanceToSqr(pointer),2.125,"rotation preserves radius");
        }

        CardDefinition single = CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\"}")).result().orElseThrow();
        check(single.deployment().size() == 1, "legacy card defaults to one deployment group");
        CardDeploymentGroup fallback = single.deployment().get(0);
        check(fallback.unit().equals(single.unit()) && fallback.count() == 1
                && fallback.formation() == CardFormation.POINT, "legacy card deployment fallback");
        check(fallback.leaderGroup() == -1, "legacy card has no leader group");
        check(fallback.sound().isEmpty(), "legacy card has no deploy sound");
        check(fallback.localPositions().equals(List.of(LocalOffset.ZERO)), "legacy card point position");

        CardDefinition mixed = CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"unit\":\"mineclash:rascal_boy\",\"rarity\":\"mineclash:common\","
                        + "\"cooldown\":40,\"deploy_time\":30,"
                        + "\"evolution\":{\"cycles\":2,\"face\":\"minecraft:textures/card/face/evolved.png\","
                        + "\"deploy\":[{\"unit\":\"mineclash:rascal_boy\",\"count\":1,"
                        + "\"formation\":\"point\"}]},\"deploy\":["
                        + "{\"unit\":\"mineclash:rascal_boy\",\"count\":1,\"formation\":\"custom\","
                        + "\"positions\":[[0.0,0.5]],"
                        + "\"sound\":\"mineclash:card.rascal_boy.deploy\","
                        + "\"end_sound\":\"mineclash:card.rascal_boy.deploy_end\"},"
                        + "{\"unit\":\"mineclash:rascal_girl\",\"count\":2,\"formation\":\"line\","
                        + "\"spacing\":0.8,\"offset\":[0.0,-0.4],\"leader_group\":0}]}"))
                .result().orElseThrow();
        check(mixed.deployment().size() == 2, "mixed deployment groups");
        check(mixed.cooldownTicks() == 40, "card cooldown parsed");
        check(mixed.deployTicks() == 30, "card deploy time parsed");
        check(mixed.deployment().get(0).unit().getPath().equals("rascal_boy"), "mixed group one unit");
        check(mixed.deployment().get(1).unit().getPath().equals("rascal_girl"), "mixed group two unit");
        check(mixed.deployment().get(1).localPositions().size() == 2, "mixed line group count");
        check(mixed.deployment().get(1).leaderGroup() == 0, "leader group is parsed");
        check(mixed.deployment().get(0).sound()
                        .map(id -> id.getPath().equals("card.rascal_boy.deploy")).orElse(false),
                "card deploy group sound parsed");
        check(mixed.deployment().get(0).endSound()
                        .map(id -> id.getPath().equals("card.rascal_boy.deploy_end")).orElse(false),
                "card deploy group tail sound parsed");
        check(mixed.evolution().orElseThrow().cycles() == 2
                        && mixed.evolution().orElseThrow().face().isPresent()
                        && mixed.evolution().orElseThrow().deploy().orElseThrow().size() == 1,
                "card evolution variant parsed");
        LocalOffset firstGirl = mixed.deployment().get(1).localPositions().get(0);
        check(Math.abs(firstGirl.x() + 0.4F) < 1.0E-5F && Math.abs(firstGirl.z() + 0.4F) < 1.0E-5F,
                "group offset is applied");
        CardDefinition repriced = mixed.withRarity(mixed.rarity().withPath("epic"));
        check(repriced.deployment().equals(mixed.deployment())
                        && repriced.deployTicks() == mixed.deployTicks()
                        && repriced.cooldownTicks() == mixed.cooldownTicks()
                        && repriced.evolution().equals(mixed.evolution()),
                "rarity replacement keeps deployment settings");
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        mixed.encode(buffer);
        check(CardDefinition.decode(buffer).equals(mixed), "card deployment network roundtrip");

        CardDeploymentGroup line = group("{\"unit\":\"mineclash:royal_recruits\",\"count\":6,"
                + "\"formation\":\"line\",\"spacing\":0.8}");
        List<LocalOffset> linePositions = line.localPositions();
        check(linePositions.size() == 6, "line formation count");
        check(Math.abs(linePositions.get(0).x() + 2.0F) < 1.0E-5F
                && Math.abs(linePositions.get(5).x() - 2.0F) < 1.0E-5F, "line formation spacing");

        CardDeploymentGroup triangle = group("{\"unit\":\"mineclash:skeleton\",\"count\":3,"
                + "\"formation\":\"triangle\",\"spacing\":0.8}");
        List<LocalOffset> trianglePositions = triangle.localPositions();
        check(trianglePositions.size() == 3, "triangle formation count");
        check(trianglePositions.get(0).z() > trianglePositions.get(1).z(), "triangle apex points forward");
        check(Math.abs(trianglePositions.get(1).x() + trianglePositions.get(2).x()) < 1.0E-5F,
                "triangle base is symmetric");

        CardDeploymentGroup square = group("{\"unit\":\"mineclash:goblin\",\"count\":4,"
                + "\"formation\":\"square\",\"spacing\":0.8}");
        check(square.localPositions().size() == 4, "square formation count");
        CardDeploymentGroup star = group("{\"unit\":\"mineclash:barbarian\",\"count\":5,"
                + "\"formation\":\"star\",\"spacing\":0.9}");
        List<LocalOffset> starPositions = star.localPositions();
        check(starPositions.size() == 5 && starPositions.get(0).equals(LocalOffset.ZERO),
                "star formation center");
        check(starPositions.stream().distinct().count() == 5, "star formation positions are distinct");
        CardDeploymentGroup hexagon = group("{\"unit\":\"mineclash:minion\",\"count\":6,"
                + "\"formation\":\"hexagon\",\"spacing\":1.0}");
        check(hexagon.localPositions().stream().distinct().count() == 6, "hexagon formation positions");
        CardDeploymentGroup scatter = group("{\"unit\":\"mineclash:skeleton\",\"count\":15,"
                + "\"formation\":\"scatter\",\"radius\":2.0}");
        List<LocalOffset> scatterPositions = scatter.localPositions();
        check(scatterPositions.size() == 15, "scatter formation count");
        check(scatterPositions.stream().allMatch(position ->
                        Math.hypot(position.x(), position.z()) <= 2.0F + 1.0E-4F),
                "scatter stays inside radius");

        CardDeploymentGroup custom = group("{\"unit\":\"mineclash:guard\",\"count\":2,"
                + "\"formation\":\"custom\",\"positions\":[[0.0,0.5],[1.0,0.0]],\"offset\":[0.5,0.0]}");
        check(custom.localPositions().stream().allMatch(position -> Math.abs(position.x() - 0.5F) < 1.0E-5F
                        || Math.abs(position.x() - 1.5F) < 1.0E-5F),
                "custom positions use group offset");

        CardDeploymentGroup zap = group("{\"unit\":\"mineclash:zappies\",\"count\":1,"
                + "\"formation\":\"point\",\"sound\":\"mineclash:card.zappies.deploy\"}");
        check(zap.sound().map(id -> id.getPath().equals("card.zappies.deploy")).orElse(false),
                "deployment group sound parsed");

        check(rejectedDeployment("{\"unit\":\"mineclash:barbarian\",\"count\":4,\"formation\":\"star\"}"),
                "star formation requires five units");
        check(rejectedDeployment("{\"unit\":\"mineclash:guard\",\"count\":2,\"formation\":\"custom\"}"),
                "custom formation requires positions");
        check(rejectedDeployment("{\"unit\":\"mineclash:guard\",\"count\":2,\"formation\":\"custom\","
                        + "\"positions\":[[0,0]]}"),
                "custom position count must match count");
        check(rejectedDeployment("{\"unit\":\"mineclash:line\",\"count\":2,\"formation\":\"line\","
                        + "\"positions\":[[0,0],[1,0]]}"),
                "named formation rejects explicit positions");
        check(rejectedCard("{\"unit\":\"mineclash:guard\",\"rarity\":\"mineclash:epic\",\"deploy\":["
                        + "{\"unit\":\"mineclash:guard\",\"count\":1,\"formation\":\"point\",\"leader_group\":0}]}"),
                "leader group cannot reference itself");
        check(rejectedCard("{\"unit\":\"mineclash:guard\",\"rarity\":\"mineclash:epic\",\"deploy\":["
                        + "{\"unit\":\"mineclash:guard\",\"count\":1,\"formation\":\"point\",\"leader_group\":1}]}"),
                "leader group must exist");
        check(rejectedCard("{\"unit\":\"mineclash:guard\",\"rarity\":\"mineclash:epic\",\"deploy\":["
                        + "{\"unit\":\"mineclash:guard\",\"count\":2,\"formation\":\"line\",\"spacing\":0.8},"
                        + "{\"unit\":\"mineclash:skeleton_servant\",\"count\":1,\"formation\":\"point\","
                        + "\"leader_group\":0}]}"),
                "leader group must contain one unit");
        check(rejectedCard("{\"unit\":\"mineclash:guard\",\"rarity\":\"mineclash:epic\",\"deploy\":["
                        + "{\"unit\":\"mineclash:guard\",\"count\":1,\"formation\":\"point\"},"
                        + "{\"unit\":\"mineclash:skeleton_servant\",\"count\":1,\"formation\":\"point\","
                        + "\"leader_group\":0},"
                        + "{\"unit\":\"mineclash:skeleton\",\"count\":1,\"formation\":\"point\","
                        + "\"leader_group\":1}]}"),
                "a leader group cannot itself have a leader");
    }

    private static CardDeploymentGroup group(String json) {
        return CardDeploymentGroup.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                .result().orElseThrow();
    }

    private static boolean rejectedDeployment(String json) {
        try {
            return CardDeploymentGroup.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                    .result().isEmpty();
        } catch (RuntimeException expected) {
            return true;
        }
    }

    private static boolean rejectedCard(String json) {
        try {
            return CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                    .result().isEmpty();
        } catch (RuntimeException expected) {
            return true;
        }
    }

    private static void cards() {
        CardRarityDefinition base = CardRarityDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"min_level\":1,\"max_level\":16,\"frame\":\"mineclash:textures/card/frame/common.png\"}"))
                .result().orElseThrow();
        check(base.minLevel() == 1 && base.maxLevel() == 16, "rarity level range");
        check(base.frame(false, false).getPath().equals("textures/card/frame/common.png"), "rarity base frame");
        check(base.frame(true, false).equals(base.frame()), "missing evolved frame falls back");
        check(base.frame(false, true).equals(base.frame()), "missing heroic frame falls back");

        CardRarityDefinition stateful = CardRarityDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"min_level\":9,\"max_level\":16,\"frame\":\"mineclash:textures/card/frame/legendary.png\","
                        + "\"evolved_frame\":\"mineclash:textures/card/frame/evolved.png\","
                        + "\"heroic_frame\":\"mineclash:textures/card/frame/heroic.png\"}")).result().orElseThrow();
        check(stateful.minLevel() == 9 && stateful.maxLevel() == 16, "rarity custom level range");
        check(stateful.frame(true, false).getPath().equals("textures/card/frame/evolved.png"), "evolved frame");
        check(stateful.frame(false, true).getPath().equals("textures/card/frame/heroic.png"), "heroic frame");

        check(CardRarityDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"min_level\":1,\"max_level\":100,\"frame\":\"mineclash:textures/card/frame/common.png\"}"))
                .result().isEmpty(), "rarity max level capped by global level range");

        boolean invertedRange = false;
        try {
            new CardRarityDefinition(9, 6, base.frame(), base.evolvedFrame(), base.heroicFrame());
        } catch (IllegalArgumentException e) {
            invertedRange = true;
        }
        check(invertedRange, "rarity min level must not exceed max level");

        CardDefinition card = CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\"}")).result().orElseThrow();
        check(card.unit().getPath().equals("barbarian"), "card unit");
        check(card.rarity().getPath().equals("common"), "card rarity");
        check(card.face().isEmpty(), "card face optional");
        check(card.elixirCost() == CardDefinition.DEFAULT_ELIXIR_COST, "card default elixir cost");
        check(card.cooldownTicks() == CardDefinition.DEFAULT_COOLDOWN_TICKS, "card default cooldown");
        check(card.deployTicks() == CardDefinition.DEFAULT_DEPLOY_TICKS, "card default deploy time");
        check(card.deployment().size() == 1 && card.deployment().get(0).sound().isEmpty(),
                "card default deploy sound absent");
        check(card.evolution().isEmpty(), "card default evolution absent");

        CardDefinition priced = CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\","
                        + "\"elixir_cost\":5,\"deploy_time\":30,"
                        + "\"deploy\":[{\"unit\":\"mineclash:barbarian\",\"count\":1,"
                        + "\"formation\":\"point\",\"sound\":\"mineclash:card.barbarians.deploy\"}]}"))
                .result().orElseThrow();
        check(priced.elixirCost() == 5, "card elixir cost");
        check(priced.deployTicks() == 30
                        && priced.deployment().get(0).sound().orElseThrow().getPath()
                        .equals("card.barbarians.deploy"),
                "card custom deploy settings");
        check(CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\",\"cooldown\":40}"))
                .result().orElseThrow().cooldownTicks() == 40, "card cooldown parsed");
        check(CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\","
                                + "\"evolution\":{\"cycles\":0}}"))
                .result().isEmpty(), "card evolution cycles must be positive");
        CardEvolution evolution = CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\","
                                + "\"evolution\":{\"cycles\":2}}"))
                .result().orElseThrow().evolution().orElseThrow();
        check(evolution.cycles() == 2, "card evolution cycles parsed");
        check(CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\",\"elixir_cost\":11}"))
                .result().isEmpty(), "card elixir cost capped at max");
        check(CardDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                        "{\"unit\":\"mineclash:barbarian\",\"rarity\":\"mineclash:common\",\"deploy_time\":"
                                + (CardDefinition.MAX_DEPLOY_TICKS + 1) + "}"))
                .result().isEmpty(), "card deploy time capped at max");

        CardDefinition missingRarity = card.withRarity(card.rarity().withPath("missing"));
        check(CardDefinitions.rarity(missingRarity).equals(CardRarityDefinition.UNDEFINED),
                "missing rarity falls back to undefined");
    }

    private static void levels() {
        check(LevelScale.factor(1) == 1, "level 1 base");
        check(LevelScale.clamp(Integer.MIN_VALUE) == 1, "minimum");
        check(LevelScale.clamp(Integer.MAX_VALUE) == 99, "maximum");
        check(LevelMode.modeOf(-1) == LevelMode.NATIVE, "unknown modes return native");
        for (LevelMode mode : LevelMode.values()) {
            for (int n = 1; n <= LevelScale.MAX; n++) {
                int packed = mode.pack(n);
                check(LevelMode.levelOf(packed) == n, "level round trip");
                check(LevelMode.modeOf(packed) == mode, "mode round trip");
                if (mode == LevelMode.NATIVE) check(packed == n, "legacy data");
                boolean scale = mode == LevelMode.NATIVE || mode == LevelMode.CARD;
                close(mode.multiplier(n), scale ? Math.pow(1.1, n - 1) : 1, "exactly one multiplier");
            }
        }
    }

    /** 实际调用服务端结算函数。测试层只读计数器，无需世界或注册表。 */
    private static void absorb() {
        Pools pools = new Pools();
        var overflow = new TestLayer(pools, false);
        var shield = new TestLayer(pools, true);
        List<HealthLayer> stack = List.of(overflow, shield);
        close(overflow.amount() / overflow.capacity(), 1, "full extra");
        close(shield.amount() / shield.capacity(), 1, "full shield");
        close(HealthLayers.absorb(stack, null, 7, 1), 0, "extra first");
        check(pools.extra == 3 && pools.armor == 5 && pools.blocks == 0, "only extra changed");
        close(HealthLayers.absorb(stack, null, 4, 1), 0, "one hit crosses layers");
        check(pools.extra == 0 && pools.armor == 4 && pools.blocks == 1, "one block event");
        close(HealthLayers.absorb(stack, null, 20, 1), 0, "real shield stops the breaking hit");
        check(pools.armor == 0 && pools.breaks == 1, "one break event");
        close(HealthLayers.absorb(stack, null, 20, 1), 20, "broken shield");
        pools.extra = 3;
        pools.armor = 5;
        pools.canBlock = false;
        close(HealthLayers.absorb(stack, null, 8, 1), 5, "bypass shield after extra");
        check(pools.armor == 5 && pools.breaks == 1, "bypass has no break callback");
        // 同一击在 2 级原生/卡牌单位上应扣 10 点，外部已缩放单位仍扣 11 点。
        for (LevelMode mode : LevelMode.values()) {
            double multiplier = mode.multiplier(2);
            int expected = mode == LevelMode.NATIVE || mode == LevelMode.CARD ? 10 : 11;
            close(HealthLayers.absorb(List.of(), null, 11, multiplier), expected, "no layers " + mode);
            pools.extra = 3;
            close(HealthLayers.absorb(List.of(overflow), null, 11, multiplier), expected - 3, "overflow to HP " + mode);
            pools.extra = 8;
            pools.armor = 5;
            pools.canBlock = true;
            close(HealthLayers.absorb(stack, null, 11, multiplier), 0, "shield stops damage " + mode);
            close(pools.armor, 13 - expected, "same mitigation before both layers " + mode);
        }
    }

    private static void close(double a, double b, String rule) {
        check(Math.abs(a - b) < .00001, rule);
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
        checked++;
    }

    private static final class Pools {
        float extra = 10, armor = 5;
        int blocks, breaks;
        boolean canBlock = true;
    }

    /** 只实现结算需要的生命层行为，避免依赖数据包或实体注册表。 */
    private static final class TestLayer implements HealthLayer {
        private final Pools pools;
        private final boolean shield;

        private TestLayer(Pools pools, boolean shield) {
            this.pools = pools;
            this.shield = shield;
        }

        @Override
        public HealthLayerDefinition definition() {
            return null;
        }

        @Override
        public float amount() {
            return shield ? pools.armor : pools.extra;
        }

        @Override
        public float capacity() {
            return shield ? 5.0F : 10.0F;
        }

        @Override
        public void setAmount(float amount) {
            if (shield) pools.armor = amount;
            else pools.extra = amount;
        }

        @Override
        public boolean canBlock(DamageSource source) {
            return !shield || pools.canBlock;
        }

        @Override
        public boolean passesExcess() {
            return !shield;
        }

        @Override
        public void onBlocked(DamageSource source) {
            if (shield) pools.blocks++;
        }

        @Override
        public void onBroken(DamageSource source) {
            if (shield) pools.breaks++;
        }
    }
}
