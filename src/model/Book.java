package model;

import datastructures.MyQueue;
import java.util.List;

/**
 * One catalogue item (a title the library owns).
 *
 * Each book owns its own FIFO hold queue: when every copy is on loan,
 * borrowers place holds and are served in the exact order they asked.
 */
public class Book {

    private final String itemId;
    private String title;
    private String author;
    private String subject;
    private int year;
    private int totalCopies;
    private int availableCopies;
    private int reservedCopies;

    private final MyQueue<HoldRequest> holdQueue = new MyQueue<HoldRequest>();

    public Book(String itemId, String title, String author, String subject, int year, int copies) {
        this.itemId = itemId;
        this.title = title;
        this.author = author;
        this.subject = subject;
        this.year = year;
        this.totalCopies = copies;
        this.availableCopies = copies;
        this.reservedCopies = 0;
    }

    // --- read-only access ------------------------------------------------------

    public String getItemId() {
        return itemId;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getSubject() {
        return subject;
    }

    public int getYear() {
        return year;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public int getReservedCopies() {
        return reservedCopies;
    }

    public int getOnLoanCopies() {
        return totalCopies - availableCopies - reservedCopies;
    }

    public MyQueue<HoldRequest> getHoldQueue() {
        return holdQueue;
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    /** The use-case rule: a hold only makes sense when the item is on loan. */
    public boolean isFullyCheckedOut() {
        return availableCopies == 0;
    }

    public boolean isWaiting(String memberId) {
        return activeHold(memberId) != null;
    }

    /** 1-based position among the borrowers still actually waiting. */
    public int queuePosition(String memberId) {
        int position = 0;
        for (HoldRequest hold : holdQueue.toList()) {
            if (!hold.isCancelled()) {
                position++;
                if (hold.getMemberId().equalsIgnoreCase(memberId)) {
                    return position;
                }
            }
        }
        return 0;
    }

    public int waitingCount() {
        int count = 0;
        for (HoldRequest hold : holdQueue.toList()) {
            if (!hold.isCancelled()) {
                count++;
            }
        }
        return count;
    }

    /** The next borrower who will be served, skipping cancelled tickets. */
    public HoldRequest nextHold() {
        for (HoldRequest hold : holdQueue.toList()) {
            if (!hold.isCancelled()) {
                return hold;
            }
        }
        return null;
    }

    public HoldRequest activeHold(String memberId) {
        List<HoldRequest> tickets = holdQueue.toList();
        for (HoldRequest ticket : tickets) {
            if (!ticket.isCancelled() && ticket.getMemberId().equalsIgnoreCase(memberId)) {
                return ticket;
            }
        }
        return null;
    }

    public String statusText() {
        if (isAvailable()) {
            return "On shelf " + availableCopies + "/" + totalCopies;
        }
        if (reservedCopies > 0 && nextHold() != null) {
            return "Held at desk for " + nextHold().getMemberName();
        }
        return waitingCount() + " hold(s), all copies out";
    }

    // --- queue operations -------------------------------------------------------

    public void placeHold(HoldRequest request) {
        holdQueue.enqueue(request);
    }

    /** Marks the ticket cancelled so the remaining queue order is untouched. */
    public boolean cancelHold(String memberId) {
        HoldRequest ticket = activeHold(memberId);
        if (ticket == null) {
            return false;
        }
        ticket.cancel();
        return true;
    }

    /** Removes cancelled tickets from the front and returns the next real one. */
    public HoldRequest serveNextHold() {
        HoldRequest next = holdQueue.peek();
        while (next != null && next.isCancelled()) {
            holdQueue.dequeue();
            next = holdQueue.peek();
        }
        if (next == null) {
            return null;
        }
        return holdQueue.dequeue();
    }

    public void dropServedHoldsFor(String memberId) {
        for (HoldRequest ticket : holdQueue.toList()) {
            if (ticket.getMemberId().equalsIgnoreCase(memberId)) {
                ticket.cancel();
            }
        }
    }

    // --- copy counters (called by LibrarySystem) ---------------------------------

    public void onCheckedOut() {
        if (availableCopies > 0) {
            availableCopies--;
        }
    }

    public void onReturnedToShelf() {
        if (availableCopies < totalCopies) {
            availableCopies++;
        }
    }

    /** Sets a copy aside for the person at the front of the hold queue. */
    public void setAsideForHold() {
        if (availableCopies > 0) {
            availableCopies--;
        }
        reservedCopies++;
    }

    /** The reserved copy leaves the library with the waiting borrower. */
    public void takeReservedCopy() {
        if (reservedCopies > 0) {
            reservedCopies--;
        }
    }

    /** A cancelled hold releases the copy it was holding back. */
    public void releaseReservedCopy() {
        if (reservedCopies > 0) {
            reservedCopies--;
            availableCopies++;
        }
    }

    public void addCopies(int delta) {
        totalCopies += delta;
        availableCopies += delta;
        if (availableCopies < 0) {
            availableCopies = 0;
        }
        if (totalCopies < 0) {
            totalCopies = 0;
        }
    }

    // --- librarian edits ---------------------------------------------------------

    public void setTitle(String title) {
        this.title = title;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public void setYear(int year) {
        this.year = year;
    }

    @Override
    public String toString() {
        return itemId + " | " + title + " | " + author;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Book)) {
            return false;
        }
        return itemId.equalsIgnoreCase(((Book) other).itemId);
    }

    @Override
    public int hashCode() {
        return itemId.toLowerCase().hashCode();
    }
}
