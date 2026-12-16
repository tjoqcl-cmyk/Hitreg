package com.example.hitreg;

import io.netty.channel.Channel;
import net.minecraft.network.NetworkManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Locates the Netty channel owned by a {@link NetworkManager}.
 *
 * MCP field/method names differ between mapping versions, so this uses a
 * type-based lookup instead of hard-coding an obfuscated name such as
 * field_147126_aw. That keeps the mod working across 1.8.9 mapping sets.
 */
public final class NetworkUtils {
    private NetworkUtils() {
    }

    public static Channel getChannel(NetworkManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("NetworkManager is null");
        }

        // Preferred path: NetworkManager.channel() exists in most 1.8.9 mappings.
        try {
            Method method = NetworkManager.class.getMethod("channel");
            Object result = method.invoke(manager);
            if (result instanceof Channel) {
                return (Channel) result;
            }
        } catch (Exception ignored) {
            // Fall through to field scanning.
        }

        // Fallback: find any declared field whose type is a Netty Channel.
        for (Field field : NetworkManager.class.getDeclaredFields()) {
            if (Channel.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(manager);
                    if (value instanceof Channel) {
                        return (Channel) value;
                    }
                } catch (Exception ignored) {
                    // Try the next candidate.
                }
            }
        }

        throw new IllegalStateException("Could not locate the Netty Channel on NetworkManager");
    }
}
