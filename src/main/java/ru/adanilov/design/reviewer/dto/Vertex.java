package ru.adanilov.design.reviewer.dto;

import lombok.Data;

@Data
public class Vertex {

  private String name;

  private String displayName;

  private String technology;

  private String domain;

  private Type type;

  private boolean gateway;

  private boolean cron;

  public enum Type {
    SERVICE,
    DATABASE,
    QUEUE,
    EXTERNAL,
    EXTERNAL_QUEUE
  }
}
