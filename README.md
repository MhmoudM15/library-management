# Library Management System - Data Structures & Use Cases Project

A comprehensive Java Swing GUI application implementing all requested actors, use cases, and custom data structures (**Doubly Linked List**, **FIFO Queue**, and **LIFO Stack**).

---

## Project Structure

```
D:\DSA\library-management\
├── README.md
├── run.bat
└── src\
    ├── ui\
    │   ├── MainFrame.java           # Sign-in window
    │   └── DashboardFrame.java      # Role-based dashboard & live data structure inspector
    ├── service\
    │   ├── LibrarySystem.java       # Core application façade & business logic
    │   └── LibraryException.java    # Custom runtime exception handler
    ├── datastructures\
    │   ├── DNode.java               # Doubly-linked node
    │   ├── SNode.java               # Singly-linked node
    │   ├── MyDoublyLinkedList.java  # Custom doubly linked list (catalogue & members)
    │   ├── MyQueue.java             # Custom FIFO queue (returns bin & book hold queues)
    │   └── MyStack.java             # Custom LIFO stack (undo history & activity log)
    ├── model\
    │   ├── Role.java                # Actor roles (Borrower, Checkout Clerk, Librarian, Administrator)
    │   ├── Book.java                # Catalogue item holding its own FIFO hold queue
    │   ├── Member.java              # System user profile
    │   ├── Loan.java                # Circulation issue record
    │   ├── HoldRequest.java         # Hold queue ticket
    │   └── LibraryPolicy.java       # Business rules (loan period, fines, limits)
    ├── undo\
    │   ├── Undoable.java            # Command interface for reversible operations
    │   └── UndoActions.java         # Concrete undo commands pushed onto the stack
    └── util\
        └── LibraryClock.java        # Simulated library clock (supports advancing days for testing)
```

---

## How Data Structures Map to this Project

1. **Doubly Linked List (`MyDoublyLinkedList`):**
   - **Where used:** Book catalogue storage, member directory, loan history.
   - **Why:** Allows fast in-place sorting (by title or author), traversal from head-to-tail or tail-to-head, and dynamic deletion/insertion without shifting arrays.
2. **FIFO Queue (`MyQueue`):**
   - **Where used:** 
     - **Returns Bin:** Returned items wait in a queue and are processed by clerks in exact First-In-First-Out order.
     - **Book Hold Queues:** When all copies of a book are on loan, borrowers join a FIFO queue; when a copy returns, the borrower at the front is automatically served.
3. **LIFO Stack (`MyStack`):**
   - **Where used:**
     - **Undo Stack:** Every staff action (checkout, return, fine payment, book addition/edit) is wrapped in a command and pushed onto the stack. Clicking **"Undo Last Action"** pops the top command and reverses the operation.
     - **Activity Log:** Recent events are stacked so the newest action appears at the top.

---

## How to Run

### Quick Launch (Windows)
Double-click `run.bat` inside `D:\DSA\library-management\`.

### Command Line
1. Open terminal in `D:\DSA\library-management`:
   ```bash
   cd D:\DSA\library-management
   ```
2. Compile and run:
   ```bash
   javac -d bin src/**/*.java
   java -cp bin ui.MainFrame
   ```

---

## Pre-configured Sign-in Accounts for Testing

When the app opens, you can sign in with any of these pre-configured accounts:

| Role | Card Number | Password | Capabilities |
| :--- | :--- | :--- | :--- |
| **Administrator** | `ADM-0001` | `admin123` | Add Clerk, Add Librarian, View Issued Books History, plus all lower roles. |
| **Librarian** | `LIB-0001` | `lib123` | Add / Delete / Edit items in catalogue, plus Clerk and Borrower use cases. |
| **Checkout Clerk** | `CLK-0001` | `clerk123` | Checkout, Check-in (Returns bin), Renew items, Record fine payments, Add/Update borrowers. |
| **Borrower** | `BRW-1001` | `pass123` | Search by title/author/subject, Place holds, Check personal info & borrowed books. |
