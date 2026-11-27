package baz.raubach.benthere.model;

import java.util.List;

public record TableResponse(
    String code,
    String message,
    List<List<Double>> durations,
    List<List<Double>> distances,
    List<Waypoint> sources,
    List<Waypoint> destinations,
    List<List<Integer>> fallbackSpeedCells
) {}