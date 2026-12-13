package datastructures;

/**
 * Node used by the singly-linked Stack and Queue implementations.
 * Only one pointer is needed because both structures only ever touch
 * one or two fixed ends of the chain.
 */
public class SNode<T> {
    public T data;
    public SNode<T> next;

    public SNode(T data) {
        this.data = data;
        this.next = null;
    }
}
