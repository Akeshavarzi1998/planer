package com.local.persianplanner;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class IsoTimeParser {
    private static final String[] PATTERNS = new String[] {
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ"
    };

    private IsoTimeParser() {
    }

    public static long parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Notification schedule.at is required");
        }

        String text = value.trim();
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ignored) {
            // Continue with ISO-8601 parsing.
        }

        for (String pattern : PATTERNS) {
            SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.US);
            format.setLenient(false);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            ParsePosition position = new ParsePosition(0);
            Date parsed = format.parse(text, position);
            if (parsed != null && position.getIndex() == text.length()) {
                return parsed.getTime();
            }
        }

        throw new IllegalArgumentException("Invalid notification timestamp: " + text);
    }
}
