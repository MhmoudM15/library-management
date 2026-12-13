package datastructures;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * DOUBLY LINKED LIST (generic).
 */
public class MyDoublyLinkedList<T> {

    private DNode<T> head;
    private DNode<T> tail;
    private int size;

    public MyDoublyLinkedList() {
        this.head = null;
        this.tail = null;
        this.size = 0;
    }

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

    public void addAt(int index, T data) {
        if (index == size) {
            add(data);
            return;
        }
        DNode<T> current = nodeAt(index);
        DNode<T> node = new DNode<T>(data);
        node.next = current;
        node.prev = current.prev;
        if (current.prev != null) {
            current.prev.next = node;
        } else {
            head = node;
        }
        current.prev = node;
        size++;
    }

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
        size--;
    }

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

    public List<T> filter(Predicate<T> condition) {
        List<T> matches = new ArrayList<>();
        DNode<T> current = head;
        while (current != null) {
            if (condition.test(current.data)) {
                matches.add(current.data);
            }
            current = current.next;
        }
        return matches;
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

    public void sort(Comparator<T> comparator) {
        if (size < 2) return;
        boolean swapped = true;
        while (swapped) {
            swapped = false;
            DNode<T> current = head;
            while (current != null && current.next != null) {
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

    public void insertSorted(T data, Comparator<T> comparator) {
        DNode<T> node = new DNode<T>(data);
        if (head == null || comparator.compare(data, head.data) < 0) {
            node.next = head;
            if (head != null) head.prev = node;
            else tail = node;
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
        if (current.next != null) current.next.prev = node;
        else tail = node;
        current.next = node;
        size++;
    }

    private DNode<T> nodeAt(int index) {
        DNode<T> current = head;
        for (int i = 0; i < index; i++) current = current.next;
        return current;
    }

    public List<T> toList() {
        List<T> list = new ArrayList<>();
        DNode<T> current = head;
        while (current != null) {
            list.add(current.data);
            current = current.next;
        }
        return list;
    }

    public List<T> toListReversed() {
        List<T> list = new ArrayList<>();
        DNode<T> current = tail;
        while (current != null) {
            list.add(current.data);
            current = current.prev;
        }
        return list;
    }

    public int size() { return size; }
}
