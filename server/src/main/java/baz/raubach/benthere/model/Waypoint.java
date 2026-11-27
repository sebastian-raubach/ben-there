package baz.raubach.benthere.model;

public record Waypoint(
    double distance,
    String name,
    Coordinate location,
    String hint
) {}