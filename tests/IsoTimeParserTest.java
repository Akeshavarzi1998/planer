public final class IsoTimeParserTest {
    public static void main(String[] args) {
        long value = com.local.persianplanner.IsoTimeParser.parse("2026-08-28T12:34:56.789Z");
        if (value != 1787920496789L) {
            throw new AssertionError("Unexpected epoch: " + value);
        }

        try {
            com.local.persianplanner.IsoTimeParser.parse("not-a-date");
            throw new AssertionError("Invalid timestamp accepted");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
}
