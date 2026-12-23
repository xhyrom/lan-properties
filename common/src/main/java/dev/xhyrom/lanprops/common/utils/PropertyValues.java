package dev.xhyrom.lanprops.common.utils;

public final class PropertyValues {
    private PropertyValues() {}

    public static boolean validNumber(String key, String value, Class<?> type) {
        try {
            long number = type == long.class ? Long.parseLong(value) : Integer.parseInt(value);
            return !"server-port".equals(key) || (number >= 1024 && number <= 65535);
        } catch (NumberFormatException ignored) {
            // An empty string or a lone minus sign is normal while editing.
            return false;
        }
    }
}
