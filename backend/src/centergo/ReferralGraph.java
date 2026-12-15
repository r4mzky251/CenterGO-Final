package centergo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The rooms of the station, and which room can send a patient to which.
// Finding a route uses breadth-first search, so it finds the shortest path.
public final class ReferralGraph {

  private final Map<String, List<String>> rooms = new LinkedHashMap<String, List<String>>();

  public ReferralGraph() {
    add("Registration", "Consultation", "Maternal Care", "Immunization", "Financial Assistance");
    add("Consultation", "Laboratory", "Pharmacy", "Dental", "Registration");
    add("Laboratory", "Pharmacy", "Consultation", "Registration");
    add("Pharmacy", "Consultation", "Registration");
    add("Dental", "Pharmacy", "Registration");
    add("Maternal Care", "Consultation", "Laboratory", "Registration");
    add("Immunization", "Consultation", "Registration");
    add("Financial Assistance", "Consultation", "Registration");
  }

  private void add(String room, String... others) {
    List<String> edges = new ArrayList<String>();
    for (int i = 0; i < others.length; i++) {
      edges.add(others[i]);
    }
    rooms.put(room, edges);
  }

  // A copy of the map, so callers cannot change our own lists by accident.
  public Map<String, List<String>> overview() {
    Map<String, List<String>> copy = new LinkedHashMap<String, List<String>>();
    for (Map.Entry<String, List<String>> entry : rooms.entrySet()) {
      copy.put(entry.getKey(), new ArrayList<String>(entry.getValue()));
    }
    return copy;
  }

  public Set<String> roomNames() {
    return new HashSet<String>(rooms.keySet());
  }

  public boolean hasRoom(String name) {
    return rooms.containsKey(name);
  }

  // Returns the rooms to walk through, or null when there is no way to get there.
  public List<String> route(String from, String to) {
    if (!hasRoom(from) || !hasRoom(to)) return null;

    Set<String> visited = new HashSet<String>();
    visited.add(from);

    Map<String, String> cameFrom = new HashMap<String, String>();
    cameFrom.put(from, from);

    SimpleQueue<String> toVisit = new SimpleQueue<String>(rooms.size());
    toVisit.enqueue(from);

    while (!toVisit.isEmpty()) {
      String room = toVisit.dequeue();
      if (room.equals(to)) break;

      List<String> next = rooms.get(room);
      for (int i = 0; i < next.size(); i++) {
        String neighbour = next.get(i);
        if (visited.contains(neighbour)) continue;
        visited.add(neighbour);
        cameFrom.put(neighbour, room);
        toVisit.enqueue(neighbour);
      }
    }

    if (!cameFrom.containsKey(to)) return null;

    List<String> route = new ArrayList<String>();
    String step = to;
    while (!step.equals(from)) {
      route.add(0, step);
      step = cameFrom.get(step);
    }
    route.add(0, from);
    return route;
  }
}
