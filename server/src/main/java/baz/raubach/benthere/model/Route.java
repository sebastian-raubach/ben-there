package baz.raubach.benthere.model;

import java.util.List;

public record Route(
    double distance,
    double duration,
    double weight,
    String weightName,
    RouteGeometry geometry,
    List<RouteLeg> legs
) {}