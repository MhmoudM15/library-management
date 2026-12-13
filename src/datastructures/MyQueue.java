package datastructures;

import java.util.ArrayList;
import java.util.List;

/**
 * QUEUE (FIFO) built from singly-linked nodes.
 *
 * Used twice in this project:
 *   1. Per-book hold queue   - borrowers waiting for a title are served in the
 *                              order they asked (First-In-First-Out).
 *   2. Returns box           - checked-in items are dropped at the rear and a
 *                              clerk processes them from the front.
 *
 * Complexity: enqueue O(1), dequeue O(1), peek O(1).
 */
public class MyQueue<T> {

    private SNode<T> front;
    private SNode<T> rear;
    private int size;

    public MyQueue() {
        this.front = null;
        this.rear = null;
        this.size = 0;
    }

    /** Adds an element at the rear of the queue. */
    public void enqueue(T data) {
        SNode<T> node = new SNode<T>(data);
        if (rear == null) {
            front = rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
        size++;
    }

    /** Removes and returns the element at the front, or null when empty. */
    public T dequeue() {
        if (front == null) {
            return null;
        }
        T data = front.data;
        front = front.next;
        if (front == null) {
            rear = null;
        }
        size--;
        return data;
    }

    /** Looks at the front element without removing it. */
    public T peek() {
        return front == null ? null : front.data;
    }

    /**
     * Removes the first element equal to the given value. Used to cancel a
     * hold: the queue is drained into a temporary list and rebuilt without the
     * cancelled ticket, which keeps the remaining order intact.
     */
    public boolean remove(T data) {
        if (data == null || front == null) {
            return false;
        }
        List<T> kept = new ArrayList<T>();
        boolean found = false;
        T current;
        while (!isEmpty()) {
            current = dequeue();
            if (!found && current.equals(data)) {
                found = true;
                continue;
            }
            kept.add(current);
        }
        for (T value : kept) {
            enqueue(value);
        }
        return found;
    }

    /** Front -> rear snapshot, exactly the order in which items will be served. */
    public List<T> toList() {
        List<T> values = new ArrayList<T>();
        SNode<T> current = front;
        while (current != null) {
            values.add(current.data);
            current = current.next;
        }
        return values;
    }

    public boolean isEmpty() {
        return front == null;
    }

    public int size() {
        return size;
    }

    /** Checks if the queue contains the given element. */
    public boolean contains(T data) {
        if (data == null) return false;
        SNode<T> current = front;
        while (current != null) {
            if (current.data.equals(data)) {
                return true;
            }
            current = current.next;
        }
        return false;
    }

    public void clear() {
        front = null;
        rear = null;
        size = 0;
    }

    /** Visual strip, e.g.  FRONT -> [A] -> [B] -> null (REAR) */
    public String render() {
        if (isEmpty()) {
            return "(empty)";
        }
        StringBuilder sb = new StringBuilder("FRONT -> ");
        SNode<T> current = front;
        while (current != null) {
            sb.append("[").append(current.data).append("] -> ");
            current = current.next;
        }
        sb.append("null <- REAR");
        return sb.toString();
    }
}
