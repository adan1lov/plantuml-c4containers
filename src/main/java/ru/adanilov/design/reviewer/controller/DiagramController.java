package ru.adanilov.design.reviewer.controller;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import lombok.SneakyThrows;
import net.sourceforge.plantuml.FileFormat;
import net.sourceforge.plantuml.FileFormatOption;
import net.sourceforge.plantuml.SourceStringReader;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.adanilov.design.reviewer.dto.AntiPatternResult;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.service.AntiPatternDetector;
import ru.adanilov.design.reviewer.service.AsyncCyclicDependencyDetector;
import ru.adanilov.design.reviewer.service.HubDetector;
import ru.adanilov.design.reviewer.service.Influence;
import ru.adanilov.design.reviewer.service.MegaServiceDetector;
import ru.adanilov.design.reviewer.service.NanoServiceDetector;
import ru.adanilov.design.reviewer.service.NoApiGatewayDetector;
import ru.adanilov.design.reviewer.service.NobodyHomeDetector;
import ru.adanilov.design.reviewer.service.PlantUmlContainerDiagramParser;
import ru.adanilov.design.reviewer.service.ServiceChainDetector;
import ru.adanilov.design.reviewer.service.SharedPersistencyDetector;
import ru.adanilov.design.reviewer.service.SyncCyclicDependencyDetector;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

@Controller
public class DiagramController {

  private static final Path PLANTUML_DIR = Path.of("src/main/resources/plantuml");

  @SneakyThrows
  @GetMapping("/")
  public String index(@RequestParam(required = false) String diagram, Model model) {
    var diagrams = listDiagrams();

    model.addAttribute("diagrams", diagrams);

    if (!diagrams.isEmpty()) {
      var selected = diagrams.contains(diagram) ? diagram : diagrams.get(0);

      var selectedFile = PLANTUML_DIR.resolve(selected);

      model.addAttribute("selected", selected);
      model.addAttribute("svg", renderSvg(selectedFile));
      addAnalysis(model, selectedFile);
    }
    return "index";
  }

  @SneakyThrows
  private void addAnalysis(Model model, Path file) {
    ContainerDiagram diagram;

    try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      diagram = new PlantUmlContainerDiagramParser().parse(reader);
    }

    var calculated = ContainerDiagramUtils.byName(diagram).values().stream()
        .sorted(Comparator.comparing(Vertex::getDisplayName))
        .toList();

    var serviceNames = calculated.stream()
        .map(Vertex::getDisplayName)
        .toList();

    var detectors = new LinkedHashMap<String, AntiPatternDetector>();

    detectors.put("Shared persistency", new SharedPersistencyDetector());
    detectors.put("Nobody Home", new NobodyHomeDetector());
    detectors.put("Cyclic dependency (sync)", new SyncCyclicDependencyDetector());
    detectors.put("Cyclic dependency (async)", new AsyncCyclicDependencyDetector());
    detectors.put("No API-gateway", new NoApiGatewayDetector());
    detectors.put("Service chain", new ServiceChainDetector());
    detectors.put("Hub-like dependency", new HubDetector());
    detectors.put("Mega service", new MegaServiceDetector());
    detectors.put("Nano service", new NanoServiceDetector());

    var rows = new ArrayList<AntiPatternResult>();

    for (var entry : detectors.entrySet()) {
      List<Vertex> participants = entry.getValue().evaluate(diagram);
      Set<String> names = new LinkedHashSet<>();
      participants.forEach(v -> names.add(v.getDisplayName()));
      rows.add(new AntiPatternResult(entry.getKey(), names));
    }

    model.addAttribute("services", serviceNames);
    model.addAttribute("antiPatterns", rows);
    model.addAttribute("di", Influence.degree(diagram, null, true));
    model.addAttribute("ic", Influence.coefficent(diagram, null, true));
  }

  @SneakyThrows
  private List<String> listDiagrams() {
    try (Stream<Path> files = Files.list(PLANTUML_DIR)) {
      return files
          .map(f -> f.getFileName().toString())
          .filter(n -> n.endsWith(".puml"))
          .sorted(String.CASE_INSENSITIVE_ORDER)
          .toList();
    }
  }

  @SneakyThrows
  private String renderSvg(Path file) {
    var source = Files.readString(file, StandardCharsets.UTF_8);

    var out = new ByteArrayOutputStream();

    new SourceStringReader(source)
        .outputImage(out, new FileFormatOption(FileFormat.SVG));

    var svg = out.toString(StandardCharsets.UTF_8);

    var svgStart = svg.indexOf("<svg");
    return svgStart >= 0 ? svg.substring(svgStart) : svg;
  }


}
