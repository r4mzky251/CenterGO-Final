package centergo;

// A stack with a fixed number of boxes. Last in, first out.
// The undo feature uses it: the newest stock change is the first one undone.
public final class SimpleStack<T> {

  private final Object[] boxes;
  private int top = 0;

  public SimpleStack(int capacity) {
    boxes = new Object[capacity];
  }

  public boolean push(T value) {
    if (top == boxes.length) {
      // Keep the newest changes by dropping the oldest entry at the bottom.
      for (int i = 1; i < boxes.length; i++) {
        boxes[i - 1] = boxes[i];
      }
      boxes[boxes.length - 1] = value;
      return true;
    }
    boxes[top] = value;
    top++;
    return true;
  }

  @SuppressWarnings("unchecked")
  public T pop() {
    if (top == 0) return null;
    top--;
    T value = (T) boxes[top];
    boxes[top] = null;
    return value;
  }

  public boolean isEmpty() {
    return top == 0;
  }

  public boolean isFull() {
    return top == boxes.length;
  }

  public int size() {
    return top;
  }
}
