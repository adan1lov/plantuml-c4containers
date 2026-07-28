package ru.adanilov.design.reviewer.util;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;

@UtilityClass
public class ContainerDiagramUtils {

  private final Set<String> EXCLUDED_TAGS = Set.of("ui", "gateway", "infra");

  public Map<String, Vertex> byName(ContainerDiagram containerDiagram) {
    var calculated = new LinkedHashMap<String, Vertex>();

    for (Vertex service : containerDiagram.getServices()) {
      if (isCalculated(service)) {
        calculated.put(service.getName(), service);
      }
    }

    return calculated;
  }

  public boolean isCalculated(Vertex service) {
    var tag = service.getDomain();

    return (tag == null || !EXCLUDED_TAGS.contains(tag.toLowerCase()))
        && !service.isGateway();
  }
}
