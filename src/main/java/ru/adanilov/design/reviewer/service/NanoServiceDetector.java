package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class NanoServiceDetector implements AntiPatternDetector {


  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    var nanoServices = new ArrayList<Vertex>();

    for (var candidate : calculated.values()) {
      if (connectedWithGateway(candidate, containerDiagram)) {
        continue;
      }

      var merged = merge(containerDiagram, candidate);

      if (merged == null) {
        continue;
      }
      var beforeic = Influence.coefficent(containerDiagram, candidate, false);

      var afteric = Influence.coefficent(merged, null, false);

      var beforedi = Influence.degree(containerDiagram, candidate, false);

      var afterdi = Influence.degree(merged, null, false);

      if (beforeic >= afteric && beforedi >= afterdi) {
        nanoServices.add(candidate);
      }
    }
    return nanoServices;
  }

  private boolean connectedWithGateway(Vertex v, ContainerDiagram containerDiagram) {
    return containerDiagram.getEdges().stream().filter(e -> e.getV().equals(v)).map(Edge::getU)
        .anyMatch(Vertex::isGateway);
  }

  private ContainerDiagram merge(ContainerDiagram diagram, Vertex candidate) {
    var edges = diagram.getEdges();

    var mergePartners = new LinkedHashSet<Vertex>();

    for (var edge : edges) {
      if (edge.getV().equals(candidate)
          && edge.getU().getType() == Vertex.Type.SERVICE
          && ContainerDiagramUtils.isCalculated(edge.getU())) {
        mergePartners.add(edge.getU());
      }
    }

    if (mergePartners.isEmpty()) {
      Set<Vertex> queuesRead = new LinkedHashSet<>();

      var onlyReads = false;

      for (Edge edge : edges) {
        if (edge.getU().equals(candidate)) {
          if (edge.getProtocol().getType() != Edge.Protocol.Type.READ
              || !isQueue(edge.getV())) {
            onlyReads = false;
            queuesRead = Set.of();
            break;
          }
          onlyReads = true;
          queuesRead.add(edge.getV());
        }
      }
      if (!onlyReads) {
        return null;
      }
      for (var edge : edges) {
        if (queuesRead.contains(edge.getV())
            && edge.getProtocol().getType() == Edge.Protocol.Type.WRITE
            && edge.getU().getType() == Vertex.Type.SERVICE
            && ContainerDiagramUtils.isCalculated(edge.getU())) {
          mergePartners.add(edge.getU());
        }
      }
      if (mergePartners.isEmpty()) {
        return null;
      }
    }

    var mergedEdges = new ArrayList<Edge>();

    Set<String> seen = new LinkedHashSet<>();

    for (var edge : edges) {
      if (!edge.getU().equals(candidate) && !edge.getV().equals(candidate)) {
        mergedEdges.add(edge);
        seen.add(edgeKey(edge));
      }
    }
    for (var edge : edges) {
      if (edge.getU().equals(candidate)) {
        for (var partner : mergePartners) {
          if (!partner.equals(edge.getV())) {
            addEdge(mergedEdges, seen, partner, edge.getV(), edge);
          }
        }
      } else if (edge.getV().equals(candidate)
          && !mergePartners.contains(edge.getU())) {
        for (Vertex partner : mergePartners) {
          addEdge(mergedEdges, seen, edge.getU(), partner, edge);
        }
      }
    }

    var merged = new ContainerDiagram();

    merged.setVertexes(withoutCandidate(diagram.getVertexes(), candidate));
    merged.setServices(withoutCandidate(diagram.getServices(), candidate));
    merged.setDatabases(diagram.getDatabases());
    merged.setQueues(diagram.getQueues());
    merged.setExternalQueues(diagram.getExternalQueues());
    merged.setExternals(diagram.getExternals());
    merged.setEdges(mergedEdges);

    return merged;
  }

  private List<Vertex> withoutCandidate(List<Vertex> vertices, Vertex candidate) {
    return vertices.stream().filter(v -> !v.equals(candidate)).toList();
  }

  private void addEdge(List<Edge> edges, Set<String> seen,
      Vertex from, Vertex to, Edge source) {
    if (from.equals(to)) {
      return;
    }

    var copy = new Edge();

    copy.setU(from);
    copy.setV(to);
    copy.setObject(source.getObject());
    copy.setProtocol(source.getProtocol());

    if (seen.add(edgeKey(copy))) {
      edges.add(copy);
    }
  }

  private boolean isQueue(Vertex v) {
    return v.getType() == Vertex.Type.QUEUE
        || v.getType() == Vertex.Type.EXTERNAL_QUEUE;
  }

  private String edgeKey(Edge e) {
    return e.getU().getName() + "->" + e.getV().getName()
        + "|" + e.getObject() + "|" + e.getProtocol().getType();
  }
}
