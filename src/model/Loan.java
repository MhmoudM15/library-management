package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import util.LibraryClock;

/**
 * One issue record. Every loan ever created stays in the history list, which is
 * what the Administrator's "View Issued Books History" use case reads.
 */
public class Loan {

    public enum Status {
        ACTIVE,
        /** Borrowed book dropped in the returns bin, waiting for a clerk. */
        AWAITING_CHECKIN,
        RETURNED,
        CANCELLED
    }

    private final String loanId;
    private final String itemId;
    private final String bookTitle;
    private final String memberId;
    private final String memberName;
    private final LocalDate checkoutDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private Status status;
    private double fine;
    private int renewals;

    public Loan(String loanId, String itemId, String bookTitle, String memberId, String memberName,
                LocalDate checkoutDate, LocalDate dueDate) {
        this.loanId = loanId;
        this.itemId = itemId;
        this.bookTitle = bookTitle;
        this.memberId = memberId;
        this.memberName = memberName;
        this.checkoutDate = checkoutDate;
        this.dueDate = dueDate;
        this.status = Status.ACTIVE;
        this.fine = 0.0;
        this.renewals = 0;
    }

    public String getLoanId() {
        return loanId;
    }

    public String getItemId() {
        return itemId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public LocalDate getCheckoutDate() {
        return checkoutDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public Status getStatus() {
        return status;
    }

    public double getFine() {
        return fine;
    }

    public int getRenewals() {
        return renewals;
    }

    public boolean isActive() {
        return status == Status.ACTIVE || status == Status.AWAITING_CHECKIN;
    }

    public boolean isOverdue() {
        return isActive() && LibraryClock.today().isAfter(dueDate);
    }

    public long daysOverdue() {
        if (!isOverdue()) {
            return 0;
        }
        return ChronoUnit.DAYS.between(dueDate, LibraryClock.today());
    }

    public long daysUntilDue() {
        return ChronoUnit.DAYS.between(LibraryClock.today(), dueDate);
    }

    /** Fine that would be charged if this loan were checked in right now. */
    public double accruedFine() {
        if (!isOverdue()) {
            return 0.0;
        }
        return LibraryPolicy.fineFor(daysOverdue());
    }

    public String statusText() {
        if (status == Status.RETURNED) {
            return "Returned";
        }
        if (status == Status.CANCELLED) {
            return "Cancelled";
        }
        if (status == Status.AWAITING_CHECKIN) {
            return "In returns bin";
        }
        if (isOverdue()) {
            return "OVERDUE " + daysOverdue() + "d";
        }
        return "On loan (" + daysUntilDue() + "d left)";
    }

    // --- mutations used by the circulation desk and the undo engine ---------------

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public void setFine(double fine) {
        this.fine = fine;
    }

    public void increaseRenewals() {
        renewals++;
    }

    public void resetRenewals() {
        if (renewals > 0) {
            renewals--;
        }
    }

    @Override
    public String toString() {
        return loanId + " | " + bookTitle + " | " + memberName;
    }
}
