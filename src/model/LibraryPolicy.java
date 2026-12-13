package model;

/**
 * Every business rule in one place, so the numbers can be changed without
 * touching the circulation code or the screens.
 */
public final class LibraryPolicy {

    /** Days a borrower may keep an item. */
    public static final int LOAN_PERIOD_DAYS = 14;

    /** Extra days granted by one renewal. */
    public static final int RENEWAL_DAYS = 14;

    /** A title may be renewed at most this many times per loan. */
    public static final int MAX_RENEWALS = 2;

    /** How many items a borrower / a staff member may hold at once. */
    public static final int MAX_ITEMS_BORROWER = 5;
    public static final int MAX_ITEMS_STAFF = 3;

    /** Charge per day, per overdue item, and the cap for a single item. */
    public static final double FINE_PER_DAY = 0.25;
    public static final double MAX_FINE_PER_ITEM = 10.00;

    /** Borrowers owing more than this cannot take anything out again. */
    public static final double FINE_PAYMENT_BLOCK = 5.00;

    /** A librarian may delete an item only when this many copies are out. */
    public static final int COPIES_ALLOWED_OUT_FOR_DELETE = 0;

    private LibraryPolicy() {
    }

    public static double fineFor(long overdueDays) {
        if (overdueDays <= 0) {
            return 0.0;
        }
        return Math.min(overdueDays * FINE_PER_DAY, MAX_FINE_PER_ITEM);
    }

    public static int itemLimitFor(Role role) {
        return role == Role.BORROWER ? MAX_ITEMS_BORROWER : MAX_ITEMS_STAFF;
    }

    public static String money(double value) {
        return "$" + String.format("%.2f", Double.valueOf(value));
    }
}
