package centergo;

import java.util.ArrayList;
import java.util.List;

// A queue with a fixed number of seats. First in, first out.
// The waiting list at the dispensing window uses it.
public final class SimpleQueue<T> {

  private final Object[] seats;
  private int front = 0;
  private int count = 0;

  public SimpleQueue(int capacity) {
    seats = new Object[capacity];
  }

  public boolean enqueue(T value) {
    if (count == seats.length) return false;
    int back = (front + count) % seats.length;
    seats[back] = value;
    count++;
    return true;
  }

  @SuppressWarnings("unchecked")
  public T dequeue() {
    if (count == 0) return null;
    T value = (T) seats[front];
    seats[front] = null;
    front = (front + 1) % seats.length;
    count--;
    return value;
  }

  // Copies the line into a list, front first.
  public List<T> toList() {
    List<T> line = new ArrayList<T>();
    for (int i = 0; i < count; i++) {
      int seat = (front + i) % seats.length;
      @SuppressWarnings("unchecked")
      T value = (T) seats[seat];
      line.add(value);
    }
    return line;
  }

  public int size() {
    return count;
  }

  public boolean isEmpty() {
    return count == 0;
  }

  public boolean isFull() {
    return count == seats.length;
  }
}
