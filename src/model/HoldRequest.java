package model;

import java.time.LocalDate;

/**
 * Element stored inside a book's FIFO hold queue.
 * The front of the queue is always the borrower who is served first when a
 * copy is returned.
 */
public class HoldRequest {

    private final String memberId;
    private final String memberName;
    private final LocalDate placedOn;
    private boolean cancelled;

    public HoldRequest(String memberId, String memberName) {
        this.memberId = memberId;
        this.memberName = memberName;
        this.placedOn = LocalDate.now();
        this.cancelled = false;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public LocalDate getPlacedOn() {
        return placedOn;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Cancelling marks the ticket instead of ripping the node out of the queue,
     * so every other borrower keeps their position. Cancelled tickets are
     * skipped when the queue is served.
     */
    public void cancel() {
        this.cancelled = true;
    }

    @Override
    public String toString() {
        return memberName + " (" + memberId + ")";
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HoldRequest)) {
            return false;
        }
        return memberId.equalsIgnoreCase(((HoldRequest) other).memberId)
                && !((HoldRequest) other).cancelled
                && !cancelled;
    }

    @Override
    public int hashCode() {
        return memberId.toLowerCase().hashCode();
    }
}
