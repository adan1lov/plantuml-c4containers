package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.dto.Vertex.Type;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class SharedPersistencyDetector implements AntiPatternDetector {

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    if (calculated.isEmpty()) {
      return List.of();
    }

    var servicesByDb = new HashMap<Vertex, Set<String>>();

    for (var edge : containerDiagram.getEdges()) {
      if (edge.getV().getType() == Type.DATABASE && calculated.containsKey(edge.getU().getName())) {
        servicesByDb.computeIfAbsent(edge.getV(), k -> new LinkedHashSet<>())
            .add(edge.getU().getName());
      }
    }

    var sharedDbs = new LinkedHashSet<>();

    servicesByDb.forEach((db, services) -> {
      if (services.size() > 1) {
        sharedDbs.add(db);
      }
    });

    if (sharedDbs.isEmpty()) {
      return List.of();
    }

    var inAntiPattern = new LinkedHashSet<Vertex>();

    for (Edge edge : containerDiagram.getEdges()) {
      if (sharedDbs.contains(edge.getV())
          && calculated.containsKey(edge.getU().getName())) {
        inAntiPattern.add(calculated.get(edge.getU().getName()));
      }
    }

    return new ArrayList<>(inAntiPattern);
  }
}
