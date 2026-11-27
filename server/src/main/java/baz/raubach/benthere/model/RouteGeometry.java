package baz.raubach.benthere.model;

import java.util.List;

public record RouteGeometry(
    String type,
    List<List<Double>> coordinates
) {}