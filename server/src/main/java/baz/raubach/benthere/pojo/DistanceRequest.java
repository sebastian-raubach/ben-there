package baz.raubach.benthere.pojo;

import baz.raubach.benthere.model.Coordinate;
import lombok.*;
import lombok.experimental.Accessors;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@Accessors(chain = true)
public class DistanceRequest
{
	private List<Integer> hillIds;
	private Coordinate    origin;
}
