package ru.adanilov.design.reviewer.dto;

import java.util.List;
import lombok.Data;

@Data
public class ContainerDiagram {

  private List<Vertex> vertexes;

  private List<Vertex> services;

  private List<Vertex> databases;

  private List<Vertex> queues;

  private List<Vertex> externalQueues;

  private List<Vertex> externals;

  private List<Edge> edges;
}
