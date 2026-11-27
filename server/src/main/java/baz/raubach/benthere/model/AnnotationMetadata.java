package baz.raubach.benthere.model;

import java.util.List;

public record AnnotationMetadata(
    List<String> datasourceNames
) {}