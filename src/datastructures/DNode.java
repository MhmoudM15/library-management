package datastructures;

/**
 * Node used by the doubly-linked list implementation.
 * Two pointers allow traversal in both directions
 * (head -> tail and tail -> head).
 */
public class DNode<T> {
    public T data;
    public DNode<T> prev;
    public DNode<T> next;

    public DNode(T data) {
        this.data = data;
        this.prev = null;
        this.next = null;
    }
}
