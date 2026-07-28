package ru.adanilov.design.reviewer.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class ServiceChainDetector implements AntiPatternDetector {

  private static final int MAX_CHAIN_VERTICES = 3;

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    Map<String, Vertex> calculated = ContainerDiagramUtils.byName(containerDiagram);

    if (calculated.isEmpty()) {
      return List.of();
    }

    var syncAdj = new HashMap<String, List<String>>();

    var chainStarts = new LinkedHashSet<String>();

    for (var edge : containerDiagram.getEdges()) {

      var from = edge.getU().getName();

      var to = edge.getV().getName();

      if (edge.getU().isGateway() && calculated.containsKey(to)) {
        chainStarts.add(to);
      }

      if (edge.getProtocol().getType() == Edge.Protocol.Type.SYNC
          && calculated.containsKey(from) && calculated.containsKey(to)) {
        syncAdj.computeIfAbsent(from, k -> new ArrayList<>()).add(to);
      }
    }

    if (chainStarts.isEmpty()) {
      return List.of();
    }

    var inAntiPattern = new LinkedHashSet<Vertex>();

    for (String start : chainStarts) {
      var path = new ArrayDeque<String>();

      path.addLast(start);
      dfs(start, syncAdj, path, calculated, inAntiPattern);
    }

    return new ArrayList<>(inAntiPattern);
  }

  private void dfs(
      String current,
      Map<String, List<String>> syncAdj,
      Deque<String> path,
      Map<String, Vertex> calculated,
      Set<Vertex> inAntiPattern
  ) {
    if (path.size() > MAX_CHAIN_VERTICES) {
      path.forEach(name -> inAntiPattern.add(calculated.get(name)));
    }

    for (String next : syncAdj.getOrDefault(current, List.of())) {
      if (path.contains(next)) {
        continue;
      }

      path.addLast(next);
      dfs(next, syncAdj, path, calculated, inAntiPattern);
      path.removeLast();
    }
  }
}
