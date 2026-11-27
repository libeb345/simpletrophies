package quaternary.simpletrophies.common.etc;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/**
 * Dates for trophies, stored as epoch seconds (same unit as the original mod).
 * Formatting follows the player's locale, which for this pack is usually zh_CN.
 */
public final class DateHelpers {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault());

    private DateHelpers() {
    }

    public static long now() {
        return Instant.now().atZone(ZoneId.systemDefault()).toEpochSecond();
    }

    public static String epochToString(long time) {
        return time == 0L ? "?" : FORMAT.format(Instant.ofEpochSecond(time));
    }
}
