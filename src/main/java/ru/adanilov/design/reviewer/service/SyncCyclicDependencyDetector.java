package ru.adanilov.design.reviewer.service;

import java.util.ArrayList;
import java.util.List;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;

public class SyncCyclicDependencyDetector implements AntiPatternDetector {

  @Override
  public List<Vertex> evaluate(ContainerDiagram containerDiagram) {
    return new ArrayList<>(CyclicDependencyAnalyzer.analyze(containerDiagram).sync());
  }
}
