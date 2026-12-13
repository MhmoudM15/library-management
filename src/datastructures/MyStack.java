package datastructures;

import java.util.ArrayList;
import java.util.List;

/**
 * STACK (LIFO) built from singly-linked nodes.
 *
 * Used twice in this project:
 *   1. Undo history  - every reversible action is pushed, and "Undo" pops the
 *                      most recent one. The newest action must be reverted
 *                      first, which is exactly what a stack guarantees.
 *   2. Activity log  - the most recent operations are shown at the top.
 *
 * Complexity: push O(1), pop O(1), peek O(1).
 */
public class MyStack<T> {

    private SNode<T> top;
    private int size;

    public MyStack() {
        this.top = null;
        this.size = 0;
    }

    /** Places an element on top of the stack. */
    public void push(T data) {
        SNode<T> node = new SNode<T>(data);
        node.next = top;
        top = node;
        size++;
    }

    /** Removes and returns the top element, or null when empty. */
    public T pop() {
        if (top == null) {
            return null;
        }
        T data = top.data;
        top = top.next;
        size--;
        return data;
    }

    /** Reads the top element without removing it. */
    public T peek() {
        return top == null ? null : top.data;
    }

    /** Top -> bottom snapshot (newest first). */
    public List<T> toList() {
        List<T> values = new ArrayList<T>();
        SNode<T> current = top;
        while (current != null) {
            values.add(current.data);
            current = current.next;
        }
        return values;
    }

    /**
     * Bottom -> top snapshot. Used by the undo engine when an action needs to
     * be replayed in the order it originally happened.
     */
    public List<T> toListOldestFirst() {
        List<T> values = toList();
        List<T> reversed = new ArrayList<T>();
        for (int i = values.size() - 1; i >= 0; i--) {
            reversed.add(values.get(i));
        }
        return reversed;
    }

    public boolean isEmpty() {
        return top == null;
    }

    public int size() {
        return size;
    }

    public void clear() {
        top = null;
        size = 0;
    }

    /** Visual strip, e.g.  [C] -> [B] -> [A] -> null  (TOP on the left) */
    public String render() {
        if (isEmpty()) {
            return "(empty)";
        }
        StringBuilder sb = new StringBuilder("TOP ");
        SNode<T> current = top;
        while (current != null) {
            sb.append("->[ ").append(current.data).append(" ] ");
            current = current.next;
        }
        sb.append("-> null");
        return sb.toString();
    }
}
