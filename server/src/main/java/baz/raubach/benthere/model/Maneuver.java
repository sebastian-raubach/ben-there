package baz.raubach.benthere.model;

public record Maneuver(
    String type,
    String modifier,
    double bearingBefore,
    double bearingAfter,
    Coordinate location,
    Integer exit
) {}