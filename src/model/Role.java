package model;

/**
 * The four actors of the system, ranked so that a higher actor inherits every
 * use case of the actors below it (exactly as the specification requires:
 * a Librarian can do everything a Checkout Clerk and a Borrower can do).
 */
public enum Role {

    BORROWER("Borrower", 1),
    CHECKOUT_CLERK("Checkout Clerk", 2),
    LIBRARIAN("Librarian", 3),
    ADMINISTRATOR("Administrator", 4);

    private final String label;
    private final int rank;

    Role(String label, int rank) {
        this.label = label;
        this.rank = rank;
    }

    public String label() {
        return label;
    }

    public int rank() {
        return rank;
    }

    /** True when this role is allowed to perform a use case owned by {@code required}. */
    public boolean atLeast(Role required) {
        return this.rank >= required.rank;
    }

    public static Role fromLabel(String label) {
        for (Role role : values()) {
            if (role.label.equalsIgnoreCase(label) || role.name().equalsIgnoreCase(label)) {
                return role;
            }
        }
        return BORROWER;
    }
}
