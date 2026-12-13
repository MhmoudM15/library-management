package datastructures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * DOUBLY LINKED LIST (generic).
 *
 * Used by the library system to store the book catalogue, the member
 * directory and the loan history. Because every node keeps both a
 * forward and a backward pointer, the catalogue can be browsed
 * head -> tail and tail -> head without copying anything.
 *
 * Complexity:
 *   add (append)      O(1)   - tail pointer
 *   addFirst          O(1)
 *   insertSorted      O(n)   - single walk to the correct position
 *   remove(T)         O(n)   - search + pointer relink, no shifting
 *   get(index)        O(n)
 *   traversal         O(n)
 */
public class MyLinkedList<T> {

    private DNode<T> head;
    private DNode<T> tail;
    private int size;

    public MyLinkedList() {
        this.head = null;
        this.tail = null;
        this.size = 0;
    }

    // ------------------------------------------------------------------
    // Insertion
    // ------------------------------------------------------------------

    /** Appends a node at the tail. O(1) thanks to the tail pointer. */
    public void add(T data) {
        DNode<T> node = new DNode<T>(data);
        if (tail == null) {
            head = tail = node;
        } else {
            tail.next = node;
            node.prev = tail;
            tail = node;
        }
        size++;
    }

    /** Inserts a node at the head. O(1). */
    public void addFirst(T data) {
        DNode<T> node = new DNode<T>(data);
        if (head == null) {
            head = tail = node;
        } else {
            node.next = head;
            head.prev = node;
            head = node;
        }
        size++;
    }

    /** Inserts a node at the given index (0-based). O(n). */
    public boolean addAt(int index, T data) {
        if (index < 0 || index > size) {
            return false;
        }
        if (index == 0) {
            addFirst(data);
            return true;
        }
        if (index == size) {
            add(data);
            return true;
        }
        DNode<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        DNode<T> node = new DNode<T>(data);
        node.prev = current.prev;
        node.next = current;
        current.prev.next = node;
        current.prev = node;
        size++;
        return true;
    }

    /**
     * Walks the list and inserts the new value before the first node that
     * sorts after it, keeping the list ordered without re-sorting it.
     * O(n).
     */
    public void insertSorted(T data, Comparator<T> comparator) {
        DNode<T> node = new DNode<T>(data);
        if (head == null || comparator.compare(data, head.data) < 0) {
            node.next = head;
            if (head != null) {
                head.prev = node;
            } else {
                tail = node;
            }
            head = node;
            size++;
            return;
        }
        DNode<T> current = head;
        while (current.next != null && comparator.compare(current.next.data, data) <= 0) {
            current = current.next;
        }
        node.prev = current;
        node.next = current.next;
        if (current.next != null) {
            current.next.prev = node;
        } else {
            tail = node;
        }
        current.next = node;
        size++;
    }

    // ------------------------------------------------------------------
    // Deletion
    // ------------------------------------------------------------------

    /** Removes the first node whose data is equal to the given value. O(n). */
    public boolean remove(T data) {
        DNode<T> current = head;
        while (current != null) {
            if (current.data.equals(data)) {
                unlink(current);
                return true;
            }
            current = current.next;
        }
        return false;
    }

    /** Removes the first node matching the predicate. O(n). */
    public boolean removeIf(Predicate<T> condition) {
        DNode<T> current = head;
        while (current != null) {
            DNode<T> next = current.next;
            if (condition.test(current.data)) {
                unlink(current);
                return true;
            }
            current = next;
        }
        return false;
    }

    public boolean removeAt(int index) {
        DNode<T> node = nodeAt(index);
        if (node == null) {
            return false;
        }
        unlink(node);
        return true;
    }

    private void unlink(DNode<T> node) {
        if (node.prev != null) {
            node.prev.next = node.next;
        } else {
            head = node.next;
        }
        if (node.next != null) {
            node.next.prev = node.prev;
        } else {
            tail = node.prev;
        }
        node.prev = null;
        node.next = null;
        size--;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    // ------------------------------------------------------------------
    // Search / access
    // ------------------------------------------------------------------

    /** First element matching the predicate, or null. O(n). */
    public T find(Predicate<T> condition) {
        DNode<T> current = head;
        while (current != null) {
            if (condition.test(current.data)) {
                return current.data;
            }
            current = current.next;
        }
        return null;
    }

    /** Every element matching the predicate. O(n). */
    public List<T> filter(Predicate<T> condition) {
        List<T> matches = new ArrayList<T>();
        DNode<T> current = head;
        while (current != null) {
            if (condition.test(current.data)) {
                matches.add(current.data);
            }
            current = current.next;
        }
        return matches;
    }

    public boolean contains(T data) {
        return find(new Predicate<T>() {
            public boolean test(T value) {
                return value.equals(data);
            }
        }) != null;
    }

    public T get(int index) {
        DNode<T> node = nodeAt(index);
        return node == null ? null : node.data;
    }

    public T first() {
        return head == null ? null : head.data;
    }

    public T last() {
        return tail == null ? null : tail.data;
    }

    public int indexOf(T data) {
        int index = 0;
        DNode<T> current = head;
        while (current != null) {
            if (current.data.equals(data)) {
                return index;
            }
            current = current.next;
            index++;
        }
        return -1;
    }

    private DNode<T> nodeAt(int index) {
        if (index < 0 || index >= size) {
            return null;
        }
        DNode<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current;
    }

    // ------------------------------------------------------------------
    // Ordering helpers
    // ------------------------------------------------------------------

    /**
     * Bubble sort that swaps the DATA held inside the nodes instead of
     * rebuilding the links, which is the classic way to sort a linked list
     * in place. O(n^2) - acceptable for the catalogue sizes used here.
     */
    public void sort(Comparator<T> comparator) {
        if (size < 2) {
            return;
        }
        boolean swapped = true;
        while (swapped) {
            swapped = false;
            DNode<T> current = head;
            while (current.next != null) {
                if (comparator.compare(current.data, current.next.data) > 0) {
                    T temp = current.data;
                    current.data = current.next.data;
                    current.next.data = temp;
                    swapped = true;
                }
                current = current.next;
            }
        }
    }

    // ------------------------------------------------------------------
    // Snapshots / views
    // ------------------------------------------------------------------

    /** Head -> tail snapshot. */
    public List<T> toList() {
        List<T> values = new ArrayList<T>();
        DNode<T> current = head;
        while (current != null) {
            values.add(current.data);
            current = current.next;
        }
        return values;
    }

    /** Tail -> head snapshot, proving the backward pointers work. */
    public List<T> toListReversed() {
        List<T> values = new ArrayList<T>();
        DNode<T> current = tail;
        while (current != null) {
            values.add(current.data);
            current = current.prev;
        }
        return values;
    }

    /** Visual chain of the structure, e.g.  null <-> [A] <-> [B] <-> null */
    public String render() {
        StringBuilder sb = new StringBuilder("null");
        DNode<T> current = head;
        while (current != null) {
            sb.append(" <-> [").append(current.data).append("]");
            current = current.next;
        }
        sb.append(" <-> null");
        return sb.toString();
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}
