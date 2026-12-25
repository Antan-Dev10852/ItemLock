package antan.itemlock.gui;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

final class DateFilters {
    private static final List<String> VALUES = List.of("", "since:1d", "since:7d", "since:30d");

    private DateFilters() {
    }

    static String current(String filter) {
        return Arrays.stream(filter.split(" ")).filter(token -> token.startsWith("since:")).findFirst().orElse("");
    }

    static String next(String filter) {
        String next = VALUES.get((VALUES.indexOf(current(filter)) + 1) % VALUES.size());
        return replace(filter, "since:", next);
    }

    static String replace(String filter, String prefix, String value) {
        String rest = Arrays.stream(filter.split(" "))
                .filter(token -> !token.isEmpty() && !token.startsWith(prefix))
                .collect(Collectors.joining(" "));
        return (rest + " " + value).trim();
    }
}
