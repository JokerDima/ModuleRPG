package dev.modulerpg;

import com.mojang.logging.LogUtils;
import dev.modulerpg.data.archetype.ItemRpgItemArchetypeSnapshotLifecycle;
import dev.modulerpg.data.instance.ItemRpgCraftingEventHandler;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgGenerationRuleReloadListener;
import dev.modulerpg.data.instance.ItemRpgSourceLootModifier;
import dev.modulerpg.data.instance.ItemRpgInstanceStateNetwork;
import dev.modulerpg.data.instance.ItemRpgInstanceStateNetworkSmokeCommand;
import dev.modulerpg.data.definition.ItemDefinitionReloadListener;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import dev.modulerpg.data.profile.ProfileSnapshotLifecycle;
import dev.modulerpg.formula.FormulaCatalogReloadListener;
import dev.modulerpg.formula.FormulaCatalogSnapshotLifecycle;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.testframework.conf.FrameworkConfiguration;
import net.neoforged.testframework.impl.MutableTestFramework;
import org.slf4j.Logger;

@Mod(ModuleRPG.MODID)
public class ModuleRPG {
    public static final String MODID = "modulerpg";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ModuleRPG(IEventBus modEventBus, ModContainer modContainer) {
        final MutableTestFramework testFramework = FrameworkConfiguration.builder(
                Identifier.fromNamespaceAndPath(MODID, "tests")
        ).build().create();
        testFramework.init(modEventBus, modContainer);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ItemRpgDataMaps::register);
        ItemRpgInstanceComponents.register(modEventBus);
        modEventBus.addListener(ItemRpgInstanceStateNetwork::register);
        ItemRpgSourceLootModifier.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(ItemDefinitionReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ItemRpgGenerationRuleReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ItemRpgCraftingEventHandler::onItemCrafted);
        NeoForge.EVENT_BUS.addListener(FormulaCatalogReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ProfileSnapshotLifecycle::onServerStarted);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ProfileSnapshotLifecycle::onServerDataLoad);
        NeoForge.EVENT_BUS.addListener(ProfileSnapshotLifecycle::onServerStopped);
        NeoForge.EVENT_BUS.addListener(ItemRpgItemArchetypeSnapshotLifecycle::onServerStarted);
        NeoForge.EVENT_BUS.addListener(
                EventPriority.LOWEST,
                ItemRpgItemArchetypeSnapshotLifecycle::onServerDataLoad
        );
        NeoForge.EVENT_BUS.addListener(ItemRpgItemArchetypeSnapshotLifecycle::onServerStopped);
        NeoForge.EVENT_BUS.addListener(FormulaCatalogSnapshotLifecycle::onServerStarted);
        NeoForge.EVENT_BUS.addListener(
                EventPriority.LOWEST,
                FormulaCatalogSnapshotLifecycle::onServerDataLoad
        );
        NeoForge.EVENT_BUS.addListener(FormulaCatalogSnapshotLifecycle::onServerStopped);
        NeoForge.EVENT_BUS.addListener(ItemRpgInstanceStateNetworkSmokeCommand::register);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("[ModuleRPG] core bootstrap — M0 skeleton");
    }
}
