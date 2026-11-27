package baz.raubach.benthere.model;

import java.util.List;

public record RouteStep(
    double distance,
    double duration,
    double weight,
    String name,
    String ref,
    String mode,
    String drivingSide,
    String geometry,
    Maneuver maneuver,
    List<Intersection> intersections
) {}