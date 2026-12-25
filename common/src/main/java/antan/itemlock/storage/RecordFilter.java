package antan.itemlock.storage;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record RecordFilter(List<String> players, List<String> items, List<String> words, Instant after, Instant before) {
    private static final Pattern AGE = Pattern.compile("(\\d{1,5})([hd])");

    public static RecordFilter parse(String text) {
        List<String> players = new ArrayList<>();
        List<String> items = new ArrayList<>();
        List<String> words = new ArrayList<>();
        Instant after = null;
        Instant before = null;
        for (String token : text.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (token.startsWith("player:")) {
                players.add(token.substring(7));
            } else if (token.startsWith("item:")) {
                items.add(token.substring(5));
            } else if (token.startsWith("since:") && instant(token.substring(6), false) != null) {
                after = instant(token.substring(6), false);
            } else if (token.startsWith("before:") && instant(token.substring(7), true) != null) {
                before = instant(token.substring(7), true);
            } else if (!token.isEmpty()) {
                words.add(token);
            }
        }
        return new RecordFilter(players, items, words, after, before);
    }

    private static Instant instant(String text, boolean end) {
        Matcher age = AGE.matcher(text);
        if (age.matches()) {
            long amount = Long.parseLong(age.group(1));
            return Instant.now().minus(age.group(2).equals("h") ? Duration.ofHours(amount) : Duration.ofDays(amount));
        }
        try {
            LocalDate date = LocalDate.parse(text);
            return (end ? date.plusDays(1) : date).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    public boolean matches(String player, String item, String time) {
        String playerText = player == null ? "" : player.toLowerCase(Locale.ROOT);
        String itemText = item == null ? "" : item.toLowerCase(Locale.ROOT);
        if (!players.stream().allMatch(playerText::contains) || !items.stream().allMatch(itemText::contains)) {
            return false;
        }
        if (!words.stream().allMatch(word -> playerText.contains(word) || itemText.contains(word))) {
            return false;
        }
        if (after == null && before == null) {
            return true;
        }
        try {
            Instant instant = Instant.parse(time);
            return (after == null || !instant.isBefore(after)) && (before == null || instant.isBefore(before));
        } catch (DateTimeParseException | NullPointerException exception) {
            return false;
        }
    }
}
