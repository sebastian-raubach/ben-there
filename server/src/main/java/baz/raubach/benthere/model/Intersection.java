package baz.raubach.benthere.model;

import java.util.List;

public record Intersection(
    Coordinate location,
    List<Integer> bearings,
    List<Boolean> entry,
    Integer in,
    Integer out,
    List<Lane> lanes
) {
    public record Lane(
        List<String> indications,
        String validIndication,
        Boolean valid
    ) {}
}