package util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * A tiny library clock.
 *
 * All date maths in the project goes through today() so that the built-in
 * "advance the clock" demo button can create overdue loans and fines without
 * the presenter having to wait two weeks.
 */
public final class LibraryClock {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static long offsetDays = 0L;

    private LibraryClock() {
    }

    public static LocalDate today() {
        return LocalDate.now().plusDays(offsetDays);
    }

    public static String todayText() {
        return today().format(FORMAT);
    }

    public static void advanceDays(int days) {
        offsetDays += days;
    }

    public static void reset() {
        offsetDays = 0L;
    }

    public static long offset() {
        return offsetDays;
    }
}
