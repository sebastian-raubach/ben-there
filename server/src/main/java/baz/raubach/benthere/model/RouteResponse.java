package baz.raubach.benthere.model;

import java.util.List;

public record RouteResponse(
    String code,
    String message,
    List<Route> routes,
    List<Waypoint> waypoints
) {}