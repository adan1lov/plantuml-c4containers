package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class MegaServiceDetector implements AntiPatternDetector {

  private static final int MAX_OBJECTS = 1;

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    if (calculated.isEmpty()) {
      return List.of();
    }

    var objectsIn = new HashMap<String, Set<String>>();

    for (var edge : containerDiagram.getEdges()) {

      var target = edge.getV().getName();

      if (calculated.containsKey(target)) {
        objectsIn.computeIfAbsent(target, k -> new HashSet<>()).add(edge.getObject());
      }
    }

    var result = new ArrayList<Vertex>();

    for (var entry : objectsIn.entrySet()) {
      if (entry.getValue().size() > MAX_OBJECTS) {
        result.add(calculated.get(entry.getKey()));
      }
    }

    return result;
  }
}
