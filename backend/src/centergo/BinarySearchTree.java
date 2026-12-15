package centergo;

import java.util.ArrayList;
import java.util.List;

// A binary search tree of medicines, using the code ("MED-0001") as the key.
// Looking a code up only walks down one path instead of checking every shelf.
public final class BinarySearchTree {

  private static class Node {
    Store.Medicine medicine;
    Node left;
    Node right;

    Node(Store.Medicine medicine) {
      this.medicine = medicine;
    }
  }

  private Node root;

  public void insert(Store.Medicine medicine) {
    root = insert(root, medicine);
  }

  private Node insert(Node node, Store.Medicine medicine) {
    if (node == null) {
      return new Node(medicine);
    }
    if (medicine.code.compareTo(node.medicine.code) < 0) {
      node.left = insert(node.left, medicine);
    } else {
      node.right = insert(node.right, medicine);
    }
    return node;
  }

  public Store.Medicine search(String code) {
    Node node = root;
    while (node != null) {
      int compared = code.compareTo(node.medicine.code);
      if (compared == 0) {
        return node.medicine;
      }
      if (compared < 0) {
        node = node.left;
      } else {
        node = node.right;
      }
    }
    return null;
  }

  // In-order walk: left side, the node, then the right side. This gives the
  // medicines sorted by code.
  public List<Store.Medicine> inOrder() {
    List<Store.Medicine> ordered = new ArrayList<Store.Medicine>();
    inOrder(root, ordered);
    return ordered;
  }

  private void inOrder(Node node, List<Store.Medicine> ordered) {
    if (node == null) return;
    inOrder(node.left, ordered);
    ordered.add(node.medicine);
    inOrder(node.right, ordered);
  }
}
