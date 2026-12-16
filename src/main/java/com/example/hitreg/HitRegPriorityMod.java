package com.example.hitreg;

import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client-side packet-priority mod for Minecraft 1.8.9.
 *
 * This does not modify reach, hitboxes, attack speed, or any other gameplay
 * rule. It only affects when already-generated attack packets are flushed
 * onto the existing TCP connection, and logs them if enabled.
 */
@Mod(
        modid = HitRegPriorityMod.MODID,
        name = HitRegPriorityMod.NAME,
        version = HitRegPriorityMod.VERSION,
        acceptedMinecraftVersions = "[1.8.9]"
)
public class HitRegPriorityMod {
    public static final String MODID = "hitregpriority";
    public static final String NAME = "HitReg Priority";
    public static final String VERSION = "1.0.0";

    private static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static HitRegPriorityMod instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();

        boolean enabled = config.getBoolean("enabled", "general", true,
                "Enable the outbound attack-packet handler.");
        boolean immediateFlush = config.getBoolean("immediateFlush", "general", true,
                "Flush ATTACK packets immediately. Vanilla already does this; helps only with packet-batching mods.");
        boolean logAttacks = config.getBoolean("logAttacks", "general", false,
                "Log every ATTACK packet to the Forge log (diagnostics only).");
        boolean tcpNoDelay = config.getBoolean("tcpNoDelay", "general", true,
                "Ensure Nagle's algorithm is disabled on the game connection.");

        config.save();

        if (enabled) {
            MinecraftForge.EVENT_BUS.register(new ConnectionListener(immediateFlush, logAttacks, tcpNoDelay));
            LOGGER.info("HitReg Priority loaded (flush={}, log={}, nodelay={})",
                    immediateFlush, logAttacks, tcpNoDelay);
        } else {
            LOGGER.info("HitReg Priority disabled in config");
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // Nothing to register here; the connection hook is installed on connect.
    }

    /** Installs/removes the pipeline handler for each server connection. */
    public static class ConnectionListener {
        private final boolean immediateFlush;
        private final boolean logAttacks;
        private final boolean tcpNoDelay;

        public ConnectionListener(boolean immediateFlush, boolean logAttacks, boolean tcpNoDelay) {
            this.immediateFlush = immediateFlush;
            this.logAttacks = logAttacks;
            this.tcpNoDelay = tcpNoDelay;
        }

        @SubscribeEvent
        public void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
            try {
                Channel channel = NetworkUtils.getChannel(event.manager);
                ChannelPipeline pipeline = channel.pipeline();

                if (tcpNoDelay) {
                    try {
                        channel.config().setOption(ChannelOption.TCP_NODELAY, true);
                    } catch (Exception exc) {
                        LOGGER.warn("Could not set TCP_NODELAY: {}", exc.getMessage());
                    }
                }

                if (pipeline.get(AttackPacketPrioritizer.HANDLER_NAME) == null) {
                    pipeline.addLast(AttackPacketPrioritizer.HANDLER_NAME,
                            new AttackPacketPrioritizer(immediateFlush, logAttacks));
                }
                LOGGER.info("Installed attack-packet priority handler on {}", channel);
            } catch (Exception exc) {
                LOGGER.error("Failed to install priority handler: {}", exc.getMessage());
            }
        }

        @SubscribeEvent
        public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            try {
                Channel channel = NetworkUtils.getChannel(event.manager);
                ChannelPipeline pipeline = channel.pipeline();
                if (pipeline.get(AttackPacketPrioritizer.HANDLER_NAME) != null) {
                    pipeline.remove(AttackPacketPrioritizer.HANDLER_NAME);
                }
            } catch (Exception ignored) {
                // Connection may already be closed; nothing to clean up.
            }
        }
    }
}
