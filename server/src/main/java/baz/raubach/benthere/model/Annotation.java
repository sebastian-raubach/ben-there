package baz.raubach.benthere.model;

import java.util.List;

public record Annotation(
    List<Double> distance,
    List<Double> duration,
    List<Double> weight,
    List<Double> speed,
    List<Integer> datasources,
    List<Long> nodes,
    AnnotationMetadata metadata
) {}