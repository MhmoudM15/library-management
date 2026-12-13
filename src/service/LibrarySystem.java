package service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import datastructures.MyDoublyLinkedList;
import datastructures.MyQueue;
import datastructures.MyStack;
import model.Book;
import model.HoldRequest;
import model.LibraryPolicy;
import model.Loan;
import model.Member;
import model.Role;
import undo.UndoActions;
import undo.Undoable;
import util.LibraryClock;

public class LibrarySystem {

    private final MyDoublyLinkedList<Book> catalog = new MyDoublyLinkedList<>();
    private final MyDoublyLinkedList<Member> members = new MyDoublyLinkedList<>();
    private final MyDoublyLinkedList<Loan> loanHistory = new MyDoublyLinkedList<>();
    private final MyQueue<Loan> returnsBin = new MyQueue<>();
    private final MyStack<Undoable> undoStack = new MyStack<>();
    private final MyStack<String> activityLog = new MyStack<>();
    private int loanSequence = 1000;

    public LibrarySystem() {
        loadSampleData();
        log("System started");
    }

    // --- authentication -------------------------------------------------------

    public Member authenticate(String cardNumber, String password) {
        Member m = findMember(cardNumber);
        if (m == null || !m.getPassword().equals(password)) {
            throw new LibraryException("Authentication failed.");
        }
        return m;
    }

    // --- search / catalogue ---------------------------------------------------

    public List<Book> search(String field, String term) {
        final String n = term.toLowerCase();
        return catalog.filter(b -> {
            if ("title".equals(field)) return b.getTitle().toLowerCase().contains(n);
            if ("author".equals(field)) return b.getAuthor().toLowerCase().contains(n);
            return b.getTitle().toLowerCase().contains(n) || b.getAuthor().toLowerCase().contains(n);
        });
    }

    public Book findBook(String id) {
        return catalog.find(b -> b.getItemId().equalsIgnoreCase(id));
    }

    public Member findMember(String id) {
        return members.find(m -> m.getMemberId().equalsIgnoreCase(id));
    }

    public Loan findLoan(String id) {
        return loanHistory.find(l -> l.getLoanId().equalsIgnoreCase(id));
    }

    public List<Loan> activeLoansFor(String memberId) {
        return loanHistory.filter(l -> l.getMemberId().equalsIgnoreCase(memberId) && l.isActive());
    }

    public List<Loan> issuedHistory() {
        return loanHistory.toListReversed();
    }

    public List<Loan> overdueLoans() {
        return loanHistory.filter(Loan::isOverdue);
    }

    public List<Member> allMembers() {
        return members.toList();
    }

    public List<Member> borrowers() {
        return members.filter(m -> m.getRole() == Role.BORROWER);
    }

    public List<Member> staffMembers() {
        return members.filter(Member::isStaff);
    }

    // --- borrower use cases ---------------------------------------------------

    public int placeHold(String itemId, String memberId) {
        Book book = requireBook(itemId);
        Member member = requireMember(memberId);
        if (book.isAvailable()) {
            throw new LibraryException(book.getTitle() + " is on the shelf — borrow it instead of placing a hold.");
        }
        if (book.isWaiting(memberId)) {
            throw new LibraryException(member.getName() + " is already in the queue for this title.");
        }
        for (Loan loan : activeLoansFor(memberId)) {
            if (loan.getItemId().equalsIgnoreCase(book.getItemId())) {
                throw new LibraryException(member.getName() + " already has this item on loan.");
            }
        }
        book.placeHold(new HoldRequest(memberId, member.getName()));
        int pos = book.queuePosition(memberId);
        pushUndo(new UndoActions.Hold(this, itemId, memberId));
        log("HOLD " + itemId + " for " + member.getName() + " at position " + pos);
        return pos;
    }

    public void cancelHold(String itemId, String memberId) {
        Book book = requireBook(itemId);
        if (!book.cancelHold(memberId)) {
            throw new LibraryException("No active hold found.");
        }
        if (book.getReservedCopies() > 0 && book.nextHold() == null) {
            book.releaseReservedCopy();
        }
        log("CANCEL hold on " + itemId + " by " + memberId);
    }

    public List<HoldRequest> holdQueue(String itemId) {
        Book book = findBook(itemId);
        return book != null ? book.getHoldQueue().toList() : new ArrayList<>();
    }

    public List<Object[]> holdsFor(String memberId) {
        List<Object[]> rows = new ArrayList<>();
        for (Book book : catalog.toList()) {
            HoldRequest ticket = book.activeHold(memberId);
            if (ticket != null) {
                rows.add(new Object[]{book.getItemId(), book.getTitle(), ticket.getPlacedOn(),
                        Integer.valueOf(book.queuePosition(memberId)),
                        book.nextHold() != null && book.nextHold().getMemberId().equalsIgnoreCase(memberId)
                                ? "Ready" : "Waiting"});
            }
        }
        return rows;
    }

    // --- clerk use cases ------------------------------------------------------

    public Loan checkout(String itemId, String memberId) {
        Book book = requireBook(itemId);
        Member member = requireMember(memberId);
        if (member.getOutstandingFines() > LibraryPolicy.FINE_PAYMENT_BLOCK) {
            throw new LibraryException(member.getName() + " owes fines above the limit. Collect first.");
        }
        int limit = LibraryPolicy.itemLimitFor(member.getRole());
        if (activeLoansFor(memberId).size() >= limit) {
            throw new LibraryException(member.getName() + " has reached the borrowing limit.");
        }
        for (Loan loan : activeLoansFor(memberId)) {
            if (loan.getItemId().equalsIgnoreCase(book.getItemId())) {
                throw new LibraryException(member.getName() + " already has this item on loan.");
            }
        }
        boolean claimedReservation = false;
        HoldRequest front = book.nextHold();
        if (front != null && front.getMemberId().equalsIgnoreCase(memberId) && book.getReservedCopies() > 0) {
            book.takeReservedCopy();
            book.serveNextHold();
            claimedReservation = true;
        } else if (!book.isAvailable()) {
            throw new LibraryException("No copy available — place a hold instead.");
        } else {
            book.onCheckedOut();
        }
        LocalDate today = LibraryClock.today();
        Loan loan = new Loan(nextLoanId(), book.getItemId(), book.getTitle(),
                memberId, member.getName(), today, today.plusDays(LibraryPolicy.LOAN_PERIOD_DAYS));
        loanHistory.add(loan);
        pushUndo(new UndoActions.Checkout(this, loan.getLoanId(), book.getItemId(), memberId));
        log("CHECKOUT " + book.getItemId() + " -> " + member.getName());
        return loan;
    }

    public void sendToReturnsBin(String itemId) {
        Book book = requireBook(itemId);
        Loan loan = newestActiveLoan(book.getItemId(), Loan.Status.ACTIVE);
        if (loan == null) throw new LibraryException("No active loan for this item.");
        if (returnsBin.contains(loan)) throw new LibraryException("Already in the returns bin.");
        loan.setStatus(Loan.Status.AWAITING_CHECKIN);
        returnsBin.enqueue(loan);
        log("BIN " + itemId + " queued for check-in");
    }

    public String processNextReturn() {
        Loan loan = returnsBin.dequeue();
        if (loan == null) throw new LibraryException("The returns bin is empty.");
        Book book = requireBook(loan.getItemId());
        Member member = requireMember(loan.getMemberId());
        double fine = loan.accruedFine();
        loan.setStatus(Loan.Status.RETURNED);
        loan.setReturnDate(LibraryClock.today());
        loan.setFine(fine);
        if (fine > 0) member.chargeFine(fine);
        book.onReturnedToShelf();
        HoldRequest served = book.serveNextHold();
        String msg = "Checked in " + book.getTitle() + " from " + member.getName();
        if (fine > 0) msg += ", fine $" + String.format("%.2f", fine);
        if (served != null) {
            book.setAsideForHold();
            msg += ". Copy set aside for " + served.getMemberName();
        }
        pushUndo(new UndoActions.Checkin(this, loan.getLoanId(), member.getMemberId(), fine, served));
        log("CHECKIN " + msg);
        return msg;
    }

    public List<Loan> returnsBinContents() {
        return returnsBin.toList();
    }

    public int pendingReturns() {
        return returnsBin.size();
    }

    public String renew(String itemId, String memberId) {
        Book book = requireBook(itemId);
        Member member = requireMember(memberId);
        Loan loan = null;
        for (Loan c : activeLoansFor(memberId)) {
            if (c.getStatus() == Loan.Status.ACTIVE && c.getItemId().equalsIgnoreCase(book.getItemId())) {
                loan = c;
            }
        }
        if (loan == null) throw new LibraryException("No active loan for this item.");
        if (loan.getRenewals() >= LibraryPolicy.MAX_RENEWALS) {
            throw new LibraryException("Maximum renewals reached.");
        }
        HoldRequest front = book.nextHold();
        if (front != null && !front.getMemberId().equalsIgnoreCase(memberId)) {
            throw new LibraryException("Another borrower is waiting in the hold queue.");
        }
        if (loan.isOverdue()) throw new LibraryException("Item is overdue — must be returned first.");
        LocalDate prev = loan.getDueDate();
        loan.setDueDate(prev.plusDays(LibraryPolicy.RENEWAL_DAYS));
        loan.increaseRenewals();
        pushUndo(new UndoActions.Renew(this, loan.getLoanId(), prev));
        log("RENEW " + book.getItemId() + " for " + member.getName());
        return "Renewed until " + loan.getDueDate();
    }

    public void payFine(String memberId, double amount) {
        Member member = requireMember(memberId);
        if (amount <= 0) throw new LibraryException("Amount must be greater than zero.");
        if (amount > member.getOutstandingFines() + 0.001) {
            throw new LibraryException("Payment exceeds outstanding balance.");
        }
        member.creditFine(amount);
        pushUndo(new UndoActions.FinePayment(this, memberId, amount));
        log("PAYMENT $" + String.format("%.2f", amount) + " from " + member.getName());
    }

    public Member addBorrower(String cardNumber, String name, String password,
                              String address, String phone, String email) {
        return createMember(Role.BORROWER, cardNumber, name, password, address, phone, email);
    }

    public void updateMemberDetails(String cardNumber, String name, String password,
                                    String address, String phone, String email) {
        Member member = requireMember(cardNumber);
        Member snapshot = new Member(member.getMemberId(), member.getName(), member.getPassword(),
                member.getRole(), member.getAddress(), member.getPhone(), member.getEmail());
        if (name != null && !name.trim().isEmpty()) member.setName(name.trim());
        if (password != null && !password.trim().isEmpty()) member.setPassword(password.trim());
        if (address != null) member.setAddress(address.trim());
        if (phone != null) member.setPhone(phone.trim());
        if (email != null) member.setEmail(email.trim());
        pushUndo(new UndoActions.MemberEdited(this, snapshot));
        log("USER updated " + cardNumber);
    }

    // --- librarian use cases --------------------------------------------------

    public Book addBook(String itemId, String title, String author, String subject, int year, int copies) {
        if (findBook(itemId) != null) throw new LibraryException("Item " + itemId + " already exists.");
        if (copies < 1) throw new LibraryException("Must have at least 1 copy.");
        Book book = new Book(itemId.toUpperCase(), title, author, subject, year, copies);
        catalog.insertSorted(book, (a, b) -> a.getItemId().compareToIgnoreCase(b.getItemId()));
        pushUndo(new UndoActions.BookAdded(this, book.getItemId()));
        log("ADDITEM " + book.getItemId() + " " + book.getTitle());
        return book;
    }

    public void updateBook(String itemId, String title, String author, String subject, int year, int totalCopies) {
        Book book = requireBook(itemId);
        Book snapshot = new Book(book.getItemId(), book.getTitle(), book.getAuthor(),
                book.getSubject(), book.getYear(), book.getTotalCopies());
        int out = book.getOnLoanCopies() + book.getReservedCopies();
        if (totalCopies < out) throw new LibraryException("Cannot reduce below copies currently out.");
        book.setTitle(title); book.setAuthor(author); book.setSubject(subject); book.setYear(year);
        book.addCopies(totalCopies - snapshot.getTotalCopies());
        pushUndo(new UndoActions.BookEdited(this, snapshot));
        log("EDITITEM " + book.getItemId());
    }

    public void deleteBook(String itemId) {
        Book book = requireBook(itemId);
        if (book.getOnLoanCopies() > 0) throw new LibraryException("All copies must be returned before deleting.");
        if (book.waitingCount() > 0) throw new LibraryException("Clear the hold queue first.");
        int idx = catalog.indexOf(book);
        catalog.remove(book);
        pushUndo(new UndoActions.BookDeleted(this, book, idx));
        log("DELETE " + book.getItemId());
    }

    // --- admin use cases ------------------------------------------------------

    public Member addClerk(String cardNumber, String name, String password,
                           String address, String phone, String email) {
        return createMember(Role.CHECKOUT_CLERK, cardNumber, name, password, address, phone, email);
    }

    public Member addLibrarian(String cardNumber, String name, String password,
                               String address, String phone, String email) {
        return createMember(Role.LIBRARIAN, cardNumber, name, password, address, phone, email);
    }

    public String nextCardNumber(Role role) {
        String prefix = "BRW-";
        if (role == Role.ADMINISTRATOR) prefix = "ADM-";
        else if (role == Role.LIBRARIAN) prefix = "LIB-";
        else if (role == Role.CHECKOUT_CLERK) prefix = "CLK-";
        
        int max = 0;
        for (Member m : members.toList()) {
            if (m.getMemberId().startsWith(prefix)) {
                try { max = Math.max(max, Integer.parseInt(m.getMemberId().substring(prefix.length()))); } catch (NumberFormatException ignored) {}
            }
        }
        return prefix + String.format("%04d", max + 1);
    }

    public String nextItemId() {
        int max = 0;
        for (Book b : catalog.toList()) {
            if (b.getItemId().startsWith("BK-")) {
                try { max = Math.max(max, Integer.parseInt(b.getItemId().substring(3))); } catch (NumberFormatException ignored) {}
            }
        }
        return "BK-" + String.format("%03d", max + 1);
    }

    private String nextLoanId() {
        loanSequence++;
        return "L-" + loanSequence;
    }

    /** Sorts the catalogue by the given field (title, author, subject). */
    public void sortCatalog(String field) {
        Comparator<Book> comparator;
        if ("author".equals(field)) {
            comparator = new Comparator<Book>() {
                @Override
                public int compare(Book a, Book b) {
                    return a.getAuthor().compareToIgnoreCase(b.getAuthor());
                }
            };
        } else if ("subject".equals(field)) {
            comparator = new Comparator<Book>() {
                @Override
                public int compare(Book a, Book b) {
                    return a.getSubject().compareToIgnoreCase(b.getSubject());
                }
            };
        } else {
            comparator = new Comparator<Book>() {
                @Override
                public int compare(Book a, Book b) {
                    return a.getTitle().compareToIgnoreCase(b.getTitle());
                }
            };
        }
        catalog.sort(comparator);
        log("Catalogue sorted by " + field);
    }

    // --- undo -----------------------------------------------------------------

    public boolean canUndo() { return !undoStack.isEmpty(); }

    public String undoLast() {
        Undoable action = undoStack.pop();
        if (action == null) throw new LibraryException("Nothing to undo.");
        String label = action.describe();
        action.undo();
        return label;
    }

    public List<Undoable> undoStackView() { return undoStack.toList(); }
    public int undoStackSize() { return undoStack.size(); }

    // --- activity log ---------------------------------------------------------

    public List<String> recentActivity() { return activityLog.toList(); }
    public void log(String message) { activityLog.push(LibraryClock.today() + " " + message); }

    // --- stats ----------------------------------------------------------------

    public int totalItems() { return catalog.size(); }
    public int totalCopies() { int s = 0; for (Book b : catalog.toList()) s += b.getTotalCopies(); return s; }
    public int availableCopies() { int s = 0; for (Book b : catalog.toList()) s += b.getAvailableCopies(); return s; }
    public int reservedCopies() { int s = 0; for (Book b : catalog.toList()) s += b.getReservedCopies(); return s; }
    public int onLoanCopies() { int s = 0; for (Loan l : loanHistory.toList()) if (l.isActive()) s++; return s; }
    public int activeHoldCount() { int s = 0; for (Book b : catalog.toList()) s += b.waitingCount(); return s; }
    public int memberCount() { return members.size(); }
    public double totalOutstandingFines() { double s = 0; for (Member m : members.toList()) s += m.getOutstandingFines(); return s; }

    public MyDoublyLinkedList<Book> catalogList() { return catalog; }
    public MyQueue<Loan> returnsBinQueue() { return returnsBin; }
    public MyStack<Undoable> undoStructure() { return undoStack; }

    public void pushUndo(Undoable action) { undoStack.push(action); }
    public void removeBookWithoutUndo(Book book) { catalog.remove(book); }
    public void insertBookAt(Book book, int index) { catalog.addAt(index, book); }
    public void removeMemberWithoutUndo(Member member) { members.remove(member); }
    public void requeueIntoReturnsBin(Loan loan) { returnsBin.enqueue(loan); }

    // --- helpers --------------------------------------------------------------

    private Member createMember(Role role, String cardNumber, String name, String password,
                                String address, String phone, String email) {
        String id = cardNumber == null || cardNumber.isBlank() ? nextCardNumber(role) : cardNumber.trim();
        if (findMember(id) != null) throw new LibraryException("Card number " + id + " already issued.");
        if (name == null || name.isBlank()) throw new LibraryException("Please enter the " + role.label() + "'s name.");
        if (password == null || password.isBlank()) throw new LibraryException("Set a sign-in password.");
        Member member = new Member(id, name.trim(), password.trim(), role,
                trim(address), trim(phone), trim(email));
        members.add(member);
        pushUndo(new UndoActions.MemberAdded(this, member.getMemberId()));
        log("NEWUSER " + member.getMemberId() + " " + member.getName() + " as " + role.label());
        return member;
    }

    private Loan newestActiveLoan(String itemId, Loan.Status status) {
        List<Loan> matches = loanHistory.filter(l -> l.getItemId().equalsIgnoreCase(itemId) && l.getStatus() == status);
        return matches.isEmpty() ? null : matches.get(matches.size() - 1);
    }

    private Book requireBook(String id) {
        Book b = findBook(id);
        if (b == null) throw new LibraryException("No item matches \"" + id + "\".");
        return b;
    }

    private Member requireMember(String id) {
        Member m = findMember(id);
        if (m == null) throw new LibraryException("No user matches \"" + id + "\".");
        return m;
    }

    private String trim(String v) { return v == null ? "" : v.trim(); }

    // --- sample data ----------------------------------------------------------

    private void loadSampleData() {
        members.add(new Member("ADM-0001", "Ada Sterling", "admin123", Role.ADMINISTRATOR,
                "14 Municipal Row", "071 111 2222", "ada@townlibrary.org"));
        members.add(new Member("LIB-0001", "Marcus Reed", "lib123", Role.LIBRARIAN,
                "8 Chandler Lane", "072 333 4444", "marcus@townlibrary.org"));
        members.add(new Member("CLK-0001", "Priya Nair", "clerk123", Role.CHECKOUT_CLERK,
                "22 Rosewood Ave", "073 555 6666", "priya@townlibrary.org"));
        members.add(new Member("BRW-1001", "Tom Alvarez", "pass123", Role.BORROWER,
                "3 Beech Street", "074 777 8888", "tom@mail.com"));
        members.add(new Member("BRW-1002", "Grace Liu", "pass123", Role.BORROWER,
                "91 Elm Court", "075 121 3141", "grace@mail.com"));
        members.add(new Member("BRW-1003", "Kofi Mensah", "pass123", Role.BORROWER,
                "5 Cedar Close", "076 159 2653", "kofi@mail.com"));
        members.add(new Member("BRW-1004", "Sara Ivanov", "pass123", Role.BORROWER,
                "17 Willow Road", "077 357 9111", "sara@mail.com"));

        catalog.add(new Book("BK-101", "The Pragmatic Programmer", "Andrew Hunt", "Software Engineering", 1999, 2));
        catalog.add(new Book("BK-102", "Clean Code", "Robert C. Martin", "Software Engineering", 2008, 1));
        catalog.add(new Book("BK-103", "Introduction to Algorithms", "Cormen et al.", "Computer Science", 2009, 3));
        catalog.add(new Book("BK-104", "The Art of Computer Programming", "Donald Knuth", "Computer Science", 1968, 1));
        catalog.add(new Book("BK-105", "Data Structures and Algorithms in Java", "Adam Drozdek", "Computer Science", 2012, 2));
        catalog.add(new Book("BK-106", "A Brief History of Time", "Stephen Hawking", "Science", 1988, 2));
        catalog.add(new Book("BK-107", "Cosmos", "Carl Sagan", "Science", 1980, 1));
        catalog.add(new Book("BK-108", "The Great Gatsby", "F. Scott Fitzgerald", "Fiction", 1925, 3));
        catalog.add(new Book("BK-109", "Pride and Prejudice", "Jane Austen", "Fiction", 1813, 2));
        catalog.add(new Book("BK-110", "Nineteen Eighty-Four", "George Orwell", "Fiction", 1949, 2));
        catalog.add(new Book("BK-111", "Sapiens", "Yuval Noah Harari", "History", 2011, 1));
        catalog.add(new Book("BK-112", "The Selfish Gene", "Richard Dawkins", "Science", 1976, 1));

        issueLoan("BK-102", "BRW-1001", -20, -6);
        issueLoan("BK-103", "BRW-1002", -4, 10);
        issueLoan("BK-107", "BRW-1004", -2, 12);

        Book cc = findBook("BK-102");
        if (cc != null) {
            cc.placeHold(new HoldRequest("BRW-1002", "Grace Liu"));
            cc.placeHold(new HoldRequest("BRW-1003", "Kofi Mensah"));
        }
    }

    private void issueLoan(String itemId, String memberId, int backdatedDays, int dueOffset) {
        Book book = findBook(itemId);
        Member member = findMember(memberId);
        if (book == null || member == null) return;
        LocalDate today = LibraryClock.today();
        Loan loan = new Loan(nextLoanId(), book.getItemId(), book.getTitle(),
                memberId, member.getName(), today.plusDays(backdatedDays),
                today.plusDays(dueOffset));
        book.onCheckedOut();
        loanHistory.add(loan);
    }
}
