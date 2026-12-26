package org.liziyowo.mineclash.api;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Optional public API boundary. Resolve symbols once, including on the old loader ID.
 * Neither the dedicated server nor the standalone client links any foreign classes.
 */
final class SpellLink {
    private SpellLink() {}

    static @Nullable String recipient() {
        ModList mods = ModList.get();
        if (mods.isLoaded("clashspell")) return "clashspell";
        return mods.isLoaded("royalespells") ? "royalespells" : null;
    }

    static @Nullable Colors colors() {
        String id = recipient();
        if (id == null) return null;
        try {
            Class<?> type = Class.forName("dev." + id + ".TeamColors", false, SpellLink.class.getClassLoader());
            var lookup = MethodHandles.publicLookup();
            var read = MethodType.methodType(int.class, LivingEntity.class);
            return new Colors(id + ":team_rgb",
                    lookup.findStatic(type, "synced", read),
                    lookup.findStatic(type, "resolve", read),
                    lookup.findStatic(type, "override", MethodType.methodType(int.class, PlayerTeam.class)),
                    lookup.findStatic(type, "set", MethodType.methodType(void.class, PlayerTeam.class, int.class)),
                    lookup.findStatic(type, "clear", MethodType.methodType(void.class, PlayerTeam.class)),
                    lookup.findStatic(type, "refresh", MethodType.methodType(void.class, LivingEntity.class)));
        } catch (ClassNotFoundException old) {
            return null; // Before the shared livery API.
        } catch (ReflectiveOperationException incompatible) {
            throw new IllegalStateException("Incompatible team colour API in " + id, incompatible);
        }
    }

    record Colors(String key, MethodHandle client, MethodHandle server, MethodHandle stored,
                  MethodHandle write, MethodHandle erase, MethodHandle update) {
        int read(LivingEntity entity, boolean synced) {
            try { return (int) (synced ? client : server).invokeExact(entity); }
            catch (Throwable ex) { throw failure(ex); }
        }

        int override(PlayerTeam team) {
            try { return (int) stored.invokeExact(team); }
            catch (Throwable ex) { throw failure(ex); }
        }

        void change(PlayerTeam team, int value) {
            try {
                if (value == TeamColors.COLORLESS) erase.invokeExact(team);
                else write.invokeExact(team, value);
            } catch (Throwable ex) { throw failure(ex); }
        }

        void refresh(LivingEntity unit) {
            try { update.invokeExact(unit); }
            catch (Throwable ex) { throw failure(ex); }
        }

        private static RuntimeException failure(Throwable ex) {
            if (ex instanceof Error error) throw error;
            if (ex instanceof RuntimeException problem) return problem;
            return new IllegalStateException("Cannot call the shared team colour API", ex);
        }
    }
}
