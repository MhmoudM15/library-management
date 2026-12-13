package undo;

/**
 * A reversible library operation.
 *
 * Every command the staff runs is wrapped in one of these and pushed onto
 * MyStack&lt;Undoable&gt;. Pressing "Undo" pops the newest entry, which is exactly
 * the Last-In-First-Out behaviour a stack exists to provide.
 */
public interface Undoable {

    /** Human-readable label shown in the stack visualiser. */
    String describe();

    /** Reverts the operation. Throws service.LibraryException when impossible. */
    void undo();
}
