package baz.raubach.benthere.model;

import java.util.List;

public record RouteLeg(
    double distance,
    double duration,
    double weight,
    String summary,
    List<RouteStep> steps,
    Annotation annotation
) {}