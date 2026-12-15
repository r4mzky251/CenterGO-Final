package centergo;

import java.util.ArrayList;
import java.util.List;

// A linked list we wrote ourselves. Each node points to the next one.
// The activity log uses it: new entries go in front, old ones drop off the back.
public final class SimpleLinkedList<T> {

  private static class Node<T> {
    T value;
    Node<T> next;

    Node(T value, Node<T> next) {
      this.value = value;
      this.next = next;
    }
  }

  private Node<T> head;
  private Node<T> tail;
  private int size;

  public void addFirst(T value) {
    if (head == null) {
      head = new Node<T>(value, null);
      tail = head;
    } else {
      head = new Node<T>(value, head);
    }
    size++;
  }

  public boolean removeLast() {
    if (head == null) return false;

    if (head == tail) {
      head = null;
      tail = null;
      size = 0;
      return true;
    }

    // Walk to the node just before the tail.
    Node<T> before = head;
    while (before.next != tail) {
      before = before.next;
    }
    before.next = null;
    tail = before;
    size--;
    return true;
  }

  public List<T> toList() {
    List<T> entries = new ArrayList<T>();
    Node<T> node = head;
    while (node != null) {
      entries.add(node.value);
      node = node.next;
    }
    return entries;
  }

  // Counted with recursion, to show how a recursive method works.
  public int count() {
    return count(head);
  }

  private int count(Node<T> node) {
    if (node == null) return 0;
    return 1 + count(node.next);
  }
}
