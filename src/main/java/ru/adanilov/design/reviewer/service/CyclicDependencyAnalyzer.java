package ru.adanilov.design.reviewer.service;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

@UtilityClass
class CyclicDependencyAnalyzer {

  Result analyze(ContainerDiagram containerDiagram) {

    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    if (calculated.size() < 2) {
      return new Result(Set.of(), Set.of());
    }

    var syncByPair = new LinkedHashMap<String, Boolean>();

    for (var edge : containerDiagram.getEdges()) {

      var from = edge.getU().getName();

      var to = edge.getV().getName();

      if (!calculated.containsKey(from) || !calculated.containsKey(to)) {
        continue;
      }

      var type = edge.getProtocol().getType();

      if (type != Edge.Protocol.Type.SYNC && type != Edge.Protocol.Type.ASYNC) {
        continue;
      }

      var isSync = type == Edge.Protocol.Type.SYNC;

      syncByPair.merge(pairKey(from, to), isSync, (oldVal, newVal) -> oldVal || newVal);
    }

    if (syncByPair.isEmpty()) {
      return new Result(Set.of(), Set.of());
    }

    var edges = syncByPair.keySet().stream()
        .map(key -> {
          int sep = key.indexOf("->");
          return new JohnsonCycles.Edge(key.substring(0, sep), key.substring(sep + 2));
        })
        .toList();

    var cycles = new JohnsonCycles(List.copyOf(calculated.keySet()), edges).findAll();

    if (cycles.isEmpty()) {
      return new Result(Set.of(), Set.of());
    }

    var syncOut = new LinkedHashSet<String>();

    var asyncOut = new LinkedHashSet<String>();

    for (var cycle : cycles) {
      for (var edge : cycle.edges()) {
        if (syncByPair.get(pairKey(edge.from(), edge.to()))) {
          syncOut.add(edge.from());
        } else {
          asyncOut.add(edge.from());
        }
      }
    }

    asyncOut.removeAll(syncOut);

    return new Result(toVertexes(syncOut, calculated), toVertexes(asyncOut, calculated));
  }

  private Set<Vertex> toVertexes(Set<String> names, Map<String, Vertex> byName) {
    var result = new LinkedHashSet<Vertex>();

    for (var name : names) {
      result.add(byName.get(name));
    }

    return result;
  }

  private String pairKey(String from, String to) {
    return from + "->" + to;
  }

  record Result(Set<Vertex> sync, Set<Vertex> async) {

  }
}
