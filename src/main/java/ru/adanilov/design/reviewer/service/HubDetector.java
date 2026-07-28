package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

public class HubDetector implements AntiPatternDetector {

  private static double encodingLength(int h, int mHub, int n, int m) {
    return Math.log((double) n * m)
        + logBinomial(n, h)
        + logBinomial(h * (n - 1), mHub)
        + logBinomial((n - h) * (n - 1), m - mHub);
  }

  private static double logBinomial(int n, int k) {
    if (k < 0 || k > n) {
      return Double.NEGATIVE_INFINITY;
    }

    k = Math.min(k, n - k);

    double sum = 0.0;

    for (int i = 1; i <= k; i++) {
      sum += Math.log(n - k + i) - Math.log(i);
    }

    return sum;
  }

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    var calculated = ContainerDiagramUtils.byName(containerDiagram);

    var n = calculated.size();

    if (n < 2) {
      return List.of();
    }

    var pairs = new LinkedHashSet<String>();

    var inDegree = new HashMap<String, Integer>();

    calculated.keySet().forEach(name -> inDegree.put(name, 0));

    for (var edge : containerDiagram.getEdges()) {

      var from = edge.getU().getName();

      var to = edge.getV().getName();

      if (calculated.containsKey(from) && calculated.containsKey(to)
          && !from.equals(to) && pairs.add(from + "->" + to)) {
        inDegree.merge(to, 1, Integer::sum);
      }
    }

    var m = pairs.size();

    if (m == 0) {
      return List.of();
    }

    var candidates = calculated.keySet().stream()
        .sorted(Comparator.comparingInt((String name) -> inDegree.get(name))
            .reversed().thenComparing(Comparator.naturalOrder()))
        .toList();

    var hubs = new ArrayList<Vertex>();

    double prevLength = encodingLength(0, 0, n, m);

    var mHub = 0;

    for (int h = 1; h <= n; h++) {
      mHub += inDegree.get(candidates.get(h - 1));

      double length = encodingLength(h, mHub, n, m);

      if (length >= prevLength) {
        break;
      }

      hubs.add(calculated.get(candidates.get(h - 1)));
      prevLength = length;
    }

    return hubs;
  }
}
