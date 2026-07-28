package ru.adanilov.design.reviewer.service;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Edge;
import ru.adanilov.design.reviewer.dto.Vertex;

public class PlantUmlContainerDiagramParser {

  public ContainerDiagram parse(Reader reader) throws IOException {
    var vertexesByAlias = new LinkedHashMap<String, Vertex>();

    var edges = new ArrayList<Edge>();

    var source = readAll(reader);

    for (var rawLine : source.split("\r?\n")) {
      var line = rawLine.trim();

      if (line.isEmpty() || line.startsWith("'")) {
        continue;
      }

      var parenIdx = line.indexOf('(');

      if (parenIdx <= 0 || !line.endsWith(")")) {
        continue;
      }

      var keyword = line.substring(0, parenIdx).trim();

      var argsString = line.substring(parenIdx + 1, line.length() - 1);

      var args = splitArgs(argsString);

      switch (keyword) {
        case "Person", "Person_Ext", "System_Ext", "System", "Container_Ext" ->
            addVertex(vertexesByAlias, args, Vertex.Type.EXTERNAL);

        case "Container", "Component" -> addVertex(vertexesByAlias, args, Vertex.Type.SERVICE);

        case "ContainerDb", "ContainerDb_Ext" ->
            addVertex(vertexesByAlias, args, Vertex.Type.DATABASE);

        case "ContainerQueue" -> addVertex(vertexesByAlias, args, Vertex.Type.QUEUE);

        case "ContainerQueue_Ext" -> addVertex(vertexesByAlias, args, Vertex.Type.EXTERNAL_QUEUE);

        case "Rel", "Rel_U", "Rel_D", "Rel_L", "Rel_R", "BiRel" -> {
          if (args.size() >= 4) {
            Vertex u = vertexesByAlias.get(args.get(0));
            Vertex v = vertexesByAlias.get(args.get(1));
            if (u == null || v == null) {
              throw new IllegalStateException(
                  "Связь ссылается на неизвестный элемент: " + line);
            }
            Edge edge = new Edge();
            edge.setU(u);
            edge.setV(v);
            edge.setObject(args.get(2));
            edge.setProtocol(parseProtocol(args.get(3)));
            edges.add(edge);
          }
        }

        default -> {
        }
      }
    }

    var vertexes = new ArrayList<>(vertexesByAlias.values());

    var diagram = new ContainerDiagram();

    diagram.setVertexes(vertexes);
    diagram.setServices(filterByType(vertexes, Vertex.Type.SERVICE));
    diagram.setDatabases(filterByType(vertexes, Vertex.Type.DATABASE));
    diagram.setQueues(filterByType(vertexes, Vertex.Type.QUEUE));
    diagram.setExternalQueues(filterByType(vertexes, Vertex.Type.EXTERNAL_QUEUE));
    diagram.setExternals(filterByType(vertexes, Vertex.Type.EXTERNAL));
    diagram.setEdges(edges);

    return diagram;
  }

  private void addVertex(Map<String, Vertex> vertexes, List<String> args,
      Vertex.Type type) {
    if (args.size() < 2) {
      return;
    }

    var alias = args.get(0);

    var displayName = args.get(1);

    var domain = extractDomain(args);

    var vertex = new Vertex();

    vertex.setName(alias);
    vertex.setDisplayName(displayName.isEmpty() ? alias : displayName);

    if (args.size() > 2 && !args.get(2).startsWith("domain=")) {
      vertex.setTechnology(args.get(2));
    }

    vertex.setDomain(domain);
    vertex.setType(type);
    vertex.setGateway(type == Vertex.Type.SERVICE
        && isGateway(alias, displayName, domain));
    vertex.setCron(type == Vertex.Type.EXTERNAL
        && ("cron".equalsIgnoreCase(domain) || isCron(alias, displayName)));
    vertexes.put(alias, vertex);
  }

  private boolean isCron(String alias, String displayName) {
    return "cron".equalsIgnoreCase(alias) || "cron".equalsIgnoreCase(displayName);
  }

  private String extractDomain(List<String> args) {
    return args.stream()
        .filter(a -> a.startsWith("domain="))
        .map(a -> a.substring("domain=".length()))
        .findFirst()
        .orElse(null);
  }

  private boolean isGateway(String alias, String name, String domain) {
    if ("gateway".equals(domain)) {
      return true;
    }

    return alias.toLowerCase(Locale.ROOT).contains("gateway")
        || name.toLowerCase(Locale.ROOT).contains("gateway");
  }

  private List<Vertex> filterByType(List<Vertex> vertexes, Vertex.Type type) {
    return vertexes.stream().filter(v -> v.getType() == type).toList();
  }

  private Edge.Protocol parseProtocol(String raw) {
    var protocol = new Edge.Protocol();

    var parts = raw.split("/", 2);

    protocol.setName(parts[0].trim());

    if (parts.length < 2 || parts[1].isBlank()) {
      throw new IllegalStateException(
          "Не указан тип взаимодействия (sync/async/read/write): " + raw);
    }

    var type = parts[1].trim().toUpperCase(Locale.ROOT);

    try {
      protocol.setType(Edge.Protocol.Type.valueOf(type));
    } catch (IllegalArgumentException e) {
      throw new IllegalStateException("Неизвестный тип протокола: " + raw, e);
    }

    return protocol;
  }

  private List<String> splitArgs(String argsString) {
    var args = new ArrayList<String>();

    var current = new StringBuilder();

    var inQuotes = false;

    for (int i = 0; i < argsString.length(); i++) {
      var c = argsString.charAt(i);

      if (c == '"') {
        inQuotes = !inQuotes;
      } else if (c == ',' && !inQuotes) {
        args.add(cleanArg(current.toString()));
        current.setLength(0);
      } else {
        current.append(c);
      }
    }
    args.add(cleanArg(current.toString()));

    return args;
  }

  private String cleanArg(String arg) {
    var cleaned = arg.trim();

    if (cleaned.startsWith("$tags=")) {
      cleaned = cleaned.substring("$tags=".length()).trim();
    }

    if (cleaned.length() >= 2 && cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
      cleaned = cleaned.substring(1, cleaned.length() - 1);
    }

    return cleaned;
  }

  private String readAll(Reader reader) throws IOException {
    var sb = new StringBuilder();

    var buffer = new char[4096];

    int n;

    while ((n = reader.read(buffer)) != -1) {
      sb.append(buffer, 0, n);
    }

    return sb.toString();
  }
}
