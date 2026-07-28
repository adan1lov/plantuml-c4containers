package ru.adanilov.design.reviewer.dto;

import lombok.Data;

@Data
public class Edge {

  private Vertex u;

  private Vertex v;

  private String object;

  private Protocol protocol;

  @Data
  public static class Protocol {

    private String name;

    private Type type;

    public enum Type {
      ASYNC,
      SYNC,
      READ,
      WRITE
    }
  }
}
