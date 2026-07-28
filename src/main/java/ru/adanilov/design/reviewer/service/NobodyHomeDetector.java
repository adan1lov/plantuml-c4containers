package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.List;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Edge.Protocol.Type;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class NobodyHomeDetector implements AntiPatternDetector {

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var result = new ArrayList<Vertex>();

    for (Vertex service : ContainerDiagramUtils.byName(containerDiagram).values()) {
      if (isNobodyHome(service, containerDiagram.getEdges())) {
        result.add(service);
      }
    }

    return result;
  }

  private boolean isNobodyHome(Vertex v, List<Edge> edges) {
    for (var e : edges) {
      if (e.getV().equals(v)) {
        return false;
      }

      if (e.getU().equals(v)
          && e.getProtocol().getType() == Type.READ
          && isQueue(e.getV())) {
        return false;
      }
    }

    return true;
  }

  private boolean isQueue(Vertex v) {
    return v.getType() == Vertex.Type.QUEUE
        || v.getType() == Vertex.Type.EXTERNAL_QUEUE;
  }
}
