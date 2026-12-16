package com.example.hitreg;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.network.play.client.C02PacketUseEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Outbound Netty handler that flushes attack packets as soon as they are
 * written to the connection.
 *
 * Important: vanilla 1.8.9 already calls writeAndFlush() for every packet.
 * On a clean client this handler is effectively a no-op; it only helps if
 * another mod buffers or batches outbound packets. It does NOT change what
 * the server accepts: reach, line-of-sight and hit validation remain
 * server-side.
 */
public class AttackPacketPrioritizer extends ChannelDuplexHandler {
    public static final String HANDLER_NAME = "hitreg_priority";

    private static final Logger LOGGER = LogManager.getLogger("HitRegPriority");

    private final boolean immediateFlush;
    private final boolean logAttacks;
    private int attackCount;

    public AttackPacketPrioritizer(boolean immediateFlush, boolean logAttacks) {
        this.immediateFlush = immediateFlush;
        this.logAttacks = logAttacks;
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        boolean attack = false;

        if (msg instanceof C02PacketUseEntity) {
            C02PacketUseEntity packet = (C02PacketUseEntity) msg;
            attack = packet.getAction() == C02PacketUseEntity.Action.ATTACK;

            if (attack) {
                attackCount++;
                if (logAttacks) {
                    LOGGER.info("attack #{} written at {} ns", attackCount, System.nanoTime());
                }
            }
        }

        ctx.write(msg, promise);

        if (attack && immediateFlush) {
            ctx.flush();
        }
    }

    public int getAttackCount() {
        return attackCount;
    }
}
