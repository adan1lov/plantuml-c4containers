package ru.adanilov.design.reviewer.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class JohnsonCycles {

  private final Map<String, List<String>> adj = new LinkedHashMap<>();

  private final List<Cycle> result = new ArrayList<>();

  private final Deque<String> path = new ArrayDeque<>();

  private final Set<String> blocked = new HashSet<>();

  private final Map<String, Set<String>> bLists = new HashMap<>();

  private String start;

  public JohnsonCycles(List<String> vertices, List<Edge> edges) {
    for (var v : vertices) {
      adj.put(v, new ArrayList<>());
    }

    for (var e : edges) {
      if (e.from().equals(e.to())) {
        result.add(new Cycle(List.of(e.from()), List.of(e)));
      } else {
        adj.get(e.from()).add(e.to());
      }
    }
  }

  public List<Cycle> findAll() {
    var nodes = new ArrayList<>(adj.keySet());

    var sIdx = 0;

    while (sIdx < nodes.size()) {
      var subNodes = new HashSet<>(nodes.subList(sIdx, nodes.size()));

      var subAdj = inducedSubgraph(subNodes);

      var sccs = tarjan(subAdj).stream().filter(scc -> scc.size() > 1).toList();

      if (sccs.isEmpty()) {
        break;
      }

      Set<String> bestScc = null;

      String s = null;

      for (var scc : sccs) {
        for (var v : scc) {
          if (s == null || nodes.indexOf(v) < nodes.indexOf(s)) {
            s = v;
            bestScc = scc;
          }
        }
      }

      var sccAdj = inducedSubgraph(bestScc);

      blocked.clear();
      bLists.clear();
      path.clear();

      this.start = s;

      circuit(s, sccAdj);

      sIdx = nodes.indexOf(s) + 1;
    }
    return result;
  }

  private boolean circuit(String v, Map<String, List<String>> g) {
    var foundCycle = false;

    path.addLast(v);
    blocked.add(v);

    for (var w : g.getOrDefault(v, List.of())) {
      if (w.equals(start)) {
        emitCycle();
        foundCycle = true;
      } else if (!blocked.contains(w)) {
        if (circuit(w, g)) {
          foundCycle = true;
        }
      }
    }

    if (foundCycle) {
      unblock(v);
    } else {
      for (String w : g.getOrDefault(v, List.of())) {
        bLists.computeIfAbsent(w, k -> new HashSet<>()).add(v);
      }
    }

    path.removeLast();
    return foundCycle;
  }

  private void unblock(String v) {
    blocked.remove(v);
    for (String u : bLists.getOrDefault(v, Set.of())) {
      if (blocked.contains(u)) {
        unblock(u);
      }
    }
    bLists.remove(v);
  }

  private void emitCycle() {
    var verts = new ArrayList<>(path);

    var edges = new ArrayList<Edge>();

    for (var i = 0; i < verts.size() - 1; i++) {
      edges.add(new Edge(verts.get(i), verts.get(i + 1)));
    }

    edges.add(new Edge(verts.get(verts.size() - 1), start));

    result.add(new Cycle(verts, edges));
  }

  private List<Set<String>> tarjan(Map<String, List<String>> g) {
    var sccs = new ArrayList<Set<String>>();

    var index = new HashMap<String, Integer>();

    var lowlink = new HashMap<String, Integer>();

    var stack = new ArrayDeque<String>();

    var onStack = new HashSet<String>();

    int[] counter = {0};

    for (String v : g.keySet()) {
      if (!index.containsKey(v)) {
        strongConnect(v, g, index, lowlink, stack, onStack, counter, sccs);
      }
    }
    return sccs;
  }

  private void strongConnect(String v, Map<String, List<String>> g, Map<String, Integer> index,
      Map<String, Integer> lowlink, Deque<String> stack, Set<String> onStack, int[] counter,
      List<Set<String>> sccs) {
    index.put(v, counter[0]);
    lowlink.put(v, counter[0]);
    counter[0]++;
    stack.push(v);
    onStack.add(v);

    for (var w : g.getOrDefault(v, List.of())) {
      if (!index.containsKey(w)) {
        strongConnect(w, g, index, lowlink, stack, onStack, counter, sccs);
        lowlink.put(v, Math.min(lowlink.get(v), lowlink.get(w)));
      } else if (onStack.contains(w)) {
        lowlink.put(v, Math.min(lowlink.get(v), index.get(w)));
      }
    }

    if (lowlink.get(v).equals(index.get(v))) {
      var scc = new HashSet<String>();
      String w;

      do {
        w = stack.pop();
        onStack.remove(w);
        scc.add(w);
      } while (!w.equals(v));

      sccs.add(scc);
    }
  }

  private Map<String, List<String>> inducedSubgraph(Set<String> keep) {
    var sub = new HashMap<String, List<String>>();

    for (var v : keep) {
      var targets = new ArrayList<String>();

      for (var w : adj.getOrDefault(v, List.of())) {
        if (keep.contains(w)) {
          targets.add(w);
        }
      }

      sub.put(v, targets);
    }
    return sub;
  }

  public record Edge(String from, String to) {

  }

  public record Cycle(List<String> vertices, List<Edge> edges) {

  }
}