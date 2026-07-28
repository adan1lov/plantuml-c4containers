package ru.adanilov.design.reviewer.dto;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AntiPatternResult {

  private String name;

  private Set<String> services;
}
