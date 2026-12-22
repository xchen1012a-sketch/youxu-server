package com.youxu.module.system.util;

import java.net.URI;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class UserAvatars {

    private static final List<String> PRESETS = List.of(
            "/avatars/avatar-blue.png", "/avatars/avatar-mint.png",
            "/avatars/avatar-pink.png", "/avatars/avatar-yellow.png");

    private UserAvatars() {
    }

    public static String randomPreset() {
        return PRESETS.get(ThreadLocalRandom.current().nextInt(PRESETS.size()));
    }

    public static boolean isValid(String avatar) {
        if (avatar == null || PRESETS.contains(avatar)) {
            return true;
        }
        try {
            URI uri = URI.create(avatar);
            return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
