package auviotre.enigmatic.legacy.compat;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import auviotre.enigmatic.legacy.compat.appleskin.AppleSkinCompatHandler;
import auviotre.enigmatic.legacy.compat.thirst.ThirstCompatHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public class CompatHandler {
    private static final CompatHandler INSTANCE = new CompatHandler();

    public static CompatHandler getInstance() {
        return INSTANCE;
    }

    public static boolean isLoaded(String id) {
        return ModList.get().isLoaded(id);
    }

    private static final Identifier NOURISHMENT = Identifier.fromNamespaceAndPath("farmersdelight", "nourishment");

    // 26.1.2 port: no compile dependency on Farmer's Delight, so the effect is looked up by id once registries are filled.
    public static @Nullable Holder<MobEffect> nourishEffect() {
        if (!isLoaded("farmersdelight")) return null;
        return BuiltInRegistries.MOB_EFFECT.get(NOURISHMENT).orElse(null);
    }

    public void register(IEventBus modEventBus) {
        if (isLoaded("appleskin") && FMLEnvironment.getDist().isClient()) {
            EnigmaticLegacy.LOGGER.info("Appleskin Compat.");
            NeoForge.EVENT_BUS.register(new AppleSkinCompatHandler());
        }
        if (isLoaded("thirst")) {
            EnigmaticLegacy.LOGGER.info("Thirst Compat.");
            NeoForge.EVENT_BUS.register(new ThirstCompatHandler());
        }
    }
}
