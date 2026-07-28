package ru.adanilov.design.reviewer.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class NoApiGatewayDetector implements AntiPatternDetector {

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    if (calculated.isEmpty()) {
      return List.of();
    }

    var gateways = new LinkedHashSet<String>();

    for (Vertex v : containerDiagram.getVertexes()) {
      if (v.isGateway() || "gateway".equalsIgnoreCase(v.getDomain())) {
        gateways.add(v.getName());
      }
    }

    var adj = new HashMap<String, List<String>>();

    for (Edge edge : containerDiagram.getEdges()) {

      var from = edge.getU().getName();

      var to = edge.getV().getName();

      if (!gateways.contains(from) && !gateways.contains(to)) {
        adj.computeIfAbsent(from, k -> new ArrayList<>()).add(to);
      }
    }

    var reachable = new LinkedHashSet<String>();

    for (var external : containerDiagram.getExternals()) {
      if (!external.isCron()) {
        reachable.addAll(bfs(external.getName(), adj));
      }
    }

    var inAntiPattern = new LinkedHashSet<Vertex>();

    for (var name : reachable) {

      var v = calculated.get(name);

      if (v != null && !"ui".equalsIgnoreCase(v.getDomain())) {
        inAntiPattern.add(v);
      }
    }

    return new ArrayList<>(inAntiPattern);
  }

  private Set<String> bfs(String start, Map<String, List<String>> adj) {
    var visited = new LinkedHashSet<String>();
    var queue = new ArrayDeque<String>();

    queue.add(start);
    visited.add(start);

    while (!queue.isEmpty()) {
      for (var next : adj.getOrDefault(queue.poll(), List.of())) {
        if (visited.add(next)) {
          queue.add(next);
        }
      }
    }

    visited.remove(start);
    return visited;
  }
}
