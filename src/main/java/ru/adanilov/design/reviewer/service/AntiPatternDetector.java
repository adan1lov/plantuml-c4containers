package ru.adanilov.design.reviewer.service;

import java.util.List;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;

public interface AntiPatternDetector {

  List<Vertex> evaluate(ContainerDiagram containerDiagram);
}
