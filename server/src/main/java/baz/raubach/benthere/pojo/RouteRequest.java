package baz.raubach.benthere.pojo;

import baz.raubach.benthere.model.Coordinate;
import lombok.*;
import lombok.experimental.Accessors;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@Accessors(chain = true)
public class RouteRequest
{
	private Coordinate    origin;
	private Coordinate    destination;
}
