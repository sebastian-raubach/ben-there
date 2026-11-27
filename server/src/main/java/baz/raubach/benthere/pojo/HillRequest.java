package baz.raubach.benthere.pojo;

import lombok.*;
import lombok.experimental.Accessors;

@NoArgsConstructor
@Getter
@Setter
@Accessors(chain = true)
public class HillRequest
{
	private String  type;
	private Boolean isNew;
	private String  name;
	private String  region;
}
