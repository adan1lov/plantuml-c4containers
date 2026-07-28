package ru.adanilov.design.reviewer.service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ru.adanilov.design.reviewer.dto.ContainerDiagram;
import ru.adanilov.design.reviewer.dto.Vertex;
import ru.adanilov.design.reviewer.util.ContainerDiagramUtils;

/**
 * Коэффициент влияния архитектуры:
 * <pre>
 * V_founded — объединение множеств всех антипаттернов;
 * I(G) = |V_SharedPersistency| + |V_NobodyHome| + |V_SyncCyclicDependency|
 *      + ½·|V_AsyncCyclicDependency| + |V_NoApiGateway| + |V_ServiceChain|
 *      + |V_HubDependency| + |V_MegaService| + |V_NanoService|
 * IC = I(G) / |V_founded|
 * </pre>
 *
 * <p>Слагаемое |V_NanoService| здесь не учитывается: коэффициент
 * используется детектором наносервисов для сравнения до/после слияния. При пустом V_founded
 * коэффициент считается равным нулю.
 */
@UtilityClass
public class Influence {

  public double coefficent(ContainerDiagram diagram, Vertex excluded, boolean includeNano) {
    Set<Vertex> founded = new HashSet<>();
    double i = 0.0;
    i += collect(new SharedPersistencyDetector().evaluate(diagram), excluded, founded);
    i += collect(new NobodyHomeDetector().evaluate(diagram), excluded, founded);
    i += collect(new SyncCyclicDependencyDetector().evaluate(diagram), excluded, founded);
    i += AsyncCyclicDependencyDetector.WEIGHT
        * collect(new AsyncCyclicDependencyDetector().evaluate(diagram), excluded, founded);
    i += collect(new NoApiGatewayDetector().evaluate(diagram), excluded, founded);
    i += collect(new ServiceChainDetector().evaluate(diagram), excluded, founded);
    i += collect(new HubDetector().evaluate(diagram), excluded, founded);
    i += collect(new MegaServiceDetector().evaluate(diagram), excluded, founded);

    if (includeNano) {
      i += collect(new NanoServiceDetector().evaluate(diagram), excluded, founded);
    }

    return founded.isEmpty() ? 0.0 : i / founded.size();
  }

  public double degree(ContainerDiagram diagram, Vertex excluded, boolean includeNano) {
    Set<Vertex> founded = new HashSet<>();

    collect(new SharedPersistencyDetector().evaluate(diagram), excluded, founded);
    collect(new NobodyHomeDetector().evaluate(diagram), excluded, founded);
    collect(new SyncCyclicDependencyDetector().evaluate(diagram), excluded, founded);
    collect(new AsyncCyclicDependencyDetector().evaluate(diagram), excluded, founded);
    collect(new NoApiGatewayDetector().evaluate(diagram), excluded, founded);
    collect(new ServiceChainDetector().evaluate(diagram), excluded, founded);
    collect(new HubDetector().evaluate(diagram), excluded, founded);
    collect(new MegaServiceDetector().evaluate(diagram), excluded, founded);

    if (includeNano) {
      collect(new NanoServiceDetector().evaluate(diagram), excluded, founded);
    }

    var stringVertexMap = ContainerDiagramUtils.byName(diagram);

    if (excluded != null) {
      stringVertexMap.remove(excluded.getName());
    }

    double size = founded.size();

    return size / stringVertexMap.size();
  }

  /**
   * Добавляет участников в V_founded, возвращает их число (без excluded).
   */
  private long collect(List<Vertex> vertices, Vertex excluded, Set<Vertex> founded) {
    return vertices.stream()
        .filter(v -> !Objects.equals(v, excluded))
        .peek(founded::add)
        .count();
  }
}
