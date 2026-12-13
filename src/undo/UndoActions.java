package undo;

import java.time.LocalDate;

import model.Book;
import model.HoldRequest;
import model.Loan;
import model.Member;
import model.Role;
import service.LibraryException;
import service.LibrarySystem;

/**
 * The reversible operations, pushed onto the undo stack by LibrarySystem.
 * Each one remembers enough of the previous state to put it back exactly,
 * which is what makes the LIFO order of the stack meaningful: the newest
 * change must always be reverted before an older one.
 */
public final class UndoActions {

    private UndoActions() {
    }

    // ------------------------------------------------------------------
    // Circulation desk
    // ------------------------------------------------------------------

    /** Undo of "Check out an item for a borrower". */
    public static final class Checkout implements Undoable {

        private final LibrarySystem system;
        private final String loanId;
        private final String itemId;
        private final String memberId;

        public Checkout(LibrarySystem system, String loanId, String itemId, String memberId) {
            this.system = system;
            this.loanId = loanId;
            this.itemId = itemId;
            this.memberId = memberId;
        }

        @Override
        public String describe() {
            return "Check-out  " + itemId + " -> " + memberId;
        }

        @Override
        public void undo() {
            Loan loan = system.findLoan(loanId);
            if (loan == null) {
                throw new LibraryException("The loan record is gone, nothing to undo.");
            }
            if (!loan.isActive()) {
                throw new LibraryException("This check-out cannot be undone: the item was already returned.");
            }
            Book book = system.findBook(itemId);
            if (book == null) {
                throw new LibraryException("This check-out cannot be undone: item " + itemId + " was deleted.");
            }
            book.onReturnedToShelf();
            loan.setStatus(Loan.Status.CANCELLED);
            system.log("UNDO   " + describe());
        }
    }

    /**
     * Undo of "Check in an item that has been returned". The loan goes back to
     * ACTIVE, the fine comes off the account, any hold that was served is
     * re-queued, and the item is placed back into the returns bin.
     */
    public static final class Checkin implements Undoable {

        private final LibrarySystem system;
        private final String loanId;
        private final String memberId;
        private final double chargedFine;
        private final HoldRequest servedHold;

        public Checkin(LibrarySystem system, String loanId, String memberId,
                       double chargedFine, HoldRequest servedHold) {
            this.system = system;
            this.loanId = loanId;
            this.memberId = memberId;
            this.chargedFine = chargedFine;
            this.servedHold = servedHold;
        }

        @Override
        public String describe() {
            return "Check-in   " + loanId + " (" + money(chargedFine) + " fine)";
        }

        @Override
        public void undo() {
            Loan loan = system.findLoan(loanId);
            if (loan == null) {
                throw new LibraryException("The loan record is gone, nothing to undo.");
            }
            if (loan.getStatus() != Loan.Status.RETURNED) {
                throw new LibraryException("This return is not finished, so there is nothing to reverse.");
            }
            Book book = system.findBook(loan.getItemId());
            if (book == null) {
                throw new LibraryException("Item " + loan.getItemId() + " was deleted, cannot reverse the return.");
            }
            if (servedHold != null) {
                book.placeHold(servedHold);
                book.releaseReservedCopy();
            }
            book.onCheckedOut();
            loan.setStatus(Loan.Status.AWAITING_CHECKIN);
            loan.setReturnDate(null);
            loan.setFine(0.0);
            Member member = system.findMember(memberId);
            if (member != null && chargedFine > 0) {
                member.creditFine(chargedFine);
            }
            system.requeueIntoReturnsBin(loan);
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Place a book on hold". */
    public static final class Hold implements Undoable {

        private final LibrarySystem system;
        private final String itemId;
        private final String memberId;

        public Hold(LibrarySystem system, String itemId, String memberId) {
            this.system = system;
            this.itemId = itemId;
            this.memberId = memberId;
        }

        @Override
        public String describe() {
            return "Hold       " + itemId + " for " + memberId;
        }

        @Override
        public void undo() {
            Book book = system.findBook(itemId);
            if (book == null) {
                throw new LibraryException("Item " + itemId + " no longer exists.");
            }
            HoldRequest front = book.nextHold();
            boolean wasAtFront = front != null && front.getMemberId().equalsIgnoreCase(memberId);
            if (!book.cancelHold(memberId)) {
                throw new LibraryException("That hold was already served or cancelled.");
            }
            if (book.getReservedCopies() > 0 && book.nextHold() == null) {
                book.releaseReservedCopy();
            }
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Renew an item". */
    public static final class Renew implements Undoable {

        private final LibrarySystem system;
        private final String loanId;
        private final LocalDate previousDueDate;

        public Renew(LibrarySystem system, String loanId, LocalDate previousDueDate) {
            this.system = system;
            this.loanId = loanId;
            this.previousDueDate = previousDueDate;
        }

        @Override
        public String describe() {
            return "Renew      " + loanId;
        }

        @Override
        public void undo() {
            Loan loan = system.findLoan(loanId);
            if (loan == null || !loan.isActive()) {
                throw new LibraryException("This renewal cannot be undone: the loan is closed.");
            }
            loan.setDueDate(previousDueDate);
            loan.resetRenewals();
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Record that a fine has been paid". */
    public static final class FinePayment implements Undoable {

        private final LibrarySystem system;
        private final String memberId;
        private final double amount;

        public FinePayment(LibrarySystem system, String memberId, double amount) {
            this.system = system;
            this.memberId = memberId;
            this.amount = amount;
        }

        @Override
        public String describe() {
            return "Fine paid  " + money(amount) + " by " + memberId;
        }

        @Override
        public void undo() {
            Member member = system.findMember(memberId);
            if (member == null) {
                throw new LibraryException("Borrower " + memberId + " no longer exists.");
            }
            member.chargeFine(amount);
            system.log("UNDO   " + describe());
        }
    }

    // ------------------------------------------------------------------
    // Collection (Librarian)
    // ------------------------------------------------------------------

    /** Undo of "Add a new item to the collection". */
    public static final class BookAdded implements Undoable {

        private final LibrarySystem system;
        private final String itemId;

        public BookAdded(LibrarySystem system, String itemId) {
            this.system = system;
            this.itemId = itemId;
        }

        @Override
        public String describe() {
            return "New item   " + itemId;
        }

        @Override
        public void undo() {
            Book book = system.findBook(itemId);
            if (book == null) {
                throw new LibraryException("Item " + itemId + " was already removed.");
            }
            if (book.getOnLoanCopies() > 0) {
                throw new LibraryException("Item " + itemId + " still has copies on loan.");
            }
            system.removeBookWithoutUndo(book);
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Delete an item from the collection" - restores it at its old node index. */
    public static final class BookDeleted implements Undoable {

        private final LibrarySystem system;
        private final Book book;
        private final int nodeIndex;

        public BookDeleted(LibrarySystem system, Book book, int nodeIndex) {
            this.system = system;
            this.book = book;
            this.nodeIndex = nodeIndex;
        }

        @Override
        public String describe() {
            return "Deleted    " + book.getItemId() + " " + book.getTitle();
        }

        @Override
        public void undo() {
            if (system.findBook(book.getItemId()) != null) {
                throw new LibraryException("Item " + book.getItemId() + " was re-added under the same id.");
            }
            system.insertBookAt(book, nodeIndex);
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Change the information the system has recorded about an item". */
    public static final class BookEdited implements Undoable {

        private final LibrarySystem system;
        private final String itemId;
        private final String previousTitle;
        private final String previousAuthor;
        private final String previousSubject;
        private final int previousYear;
        private final int previousCopies;

        public BookEdited(LibrarySystem system, Book snapshot) {
            this.system = system;
            this.itemId = snapshot.getItemId();
            this.previousTitle = snapshot.getTitle();
            this.previousAuthor = snapshot.getAuthor();
            this.previousSubject = snapshot.getSubject();
            this.previousYear = snapshot.getYear();
            this.previousCopies = snapshot.getTotalCopies();
        }

        @Override
        public String describe() {
            return "Edited     " + itemId;
        }

        @Override
        public void undo() {
            Book book = system.findBook(itemId);
            if (book == null) {
                throw new LibraryException("Item " + itemId + " was deleted, so the edit cannot be undone.");
            }
            book.setTitle(previousTitle);
            book.setAuthor(previousAuthor);
            book.setSubject(previousSubject);
            book.setYear(previousYear);
            book.addCopies(previousCopies - book.getTotalCopies());
            system.log("UNDO   " + describe());
        }
    }

    // ------------------------------------------------------------------
    // People (Clerk / Librarian / Administrator)
    // ------------------------------------------------------------------

    /** Undo of "Add a new borrower", "Add clerk" and "Add librarian". */
    public static final class MemberAdded implements Undoable {

        private final LibrarySystem system;
        private final String memberId;

        public MemberAdded(LibrarySystem system, String memberId) {
            this.system = system;
            this.memberId = memberId;
        }

        @Override
        public String describe() {
            return "New user   " + memberId;
        }

        @Override
        public void undo() {
            Member member = system.findMember(memberId);
            if (member == null) {
                throw new LibraryException("User " + memberId + " was already removed.");
            }
            if (!system.activeLoansFor(memberId).isEmpty()) {
                throw new LibraryException(member.getName() + " still has items on loan.");
            }
            system.removeMemberWithoutUndo(member);
            system.log("UNDO   " + describe());
        }
    }

    /** Undo of "Update a borrower's personal information". */
    public static final class MemberEdited implements Undoable {

        private final LibrarySystem system;
        private final String memberId;
        private final String previousName;
        private final String previousPassword;
        private final Role previousRole;
        private final String previousAddress;
        private final String previousPhone;
        private final String previousEmail;

        public MemberEdited(LibrarySystem system, Member snapshot) {
            this.system = system;
            this.memberId = snapshot.getMemberId();
            this.previousName = snapshot.getName();
            this.previousPassword = snapshot.getPassword();
            this.previousRole = snapshot.getRole();
            this.previousAddress = snapshot.getAddress();
            this.previousPhone = snapshot.getPhone();
            this.previousEmail = snapshot.getEmail();
        }

        @Override
        public String describe() {
            return "Edited     " + memberId;
        }

        @Override
        public void undo() {
            Member member = system.findMember(memberId);
            if (member == null) {
                throw new LibraryException("User " + memberId + " no longer exists.");
            }
            member.setName(previousName);
            member.setPassword(previousPassword);
            member.setRole(previousRole);
            member.setAddress(previousAddress);
            member.setPhone(previousPhone);
            member.setEmail(previousEmail);
            system.log("UNDO   " + describe());
        }
    }

    private static String money(double value) {
        return "$" + String.format("%.2f", Double.valueOf(value));
    }
}
