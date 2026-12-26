package br.com.wdc.petshop.domain.user;

import java.util.Arrays;
import java.util.Locale;

/** A user's avatar: the initials of their name and a hue from their key, drawn the same everywhere. */
public final class UserAvatar {

    private UserAvatar() {
    }

    /** The initials of the first and the last names, in capitals: {@code "Ana Ribeiro"} → {@code "AR"}. */
    public static String initialsOf(String name) {
        if (name == null) {
            return "";
        }
        var parts = Arrays.stream(name.trim()
                .split("\\s+"))
                .filter(part -> !part.isEmpty())
                .toList();
        if (parts.isEmpty()) {
            return "";
        }
        var first = parts.get(0)
                .substring(0, 1);
        var last = parts.size() > 1 ? parts.get(parts.size() - 1)
                .substring(0, 1) : "";
        return (first + last).toUpperCase(Locale.ROOT);
    }

    /** The hue of the avatar, 0 to 359, from the user's key: neighbors get hues far apart. */
    public static int hueOf(long id) {
        return (int) Math.floorMod((id - 1) * 67 + 200, 360L);
    }
}
