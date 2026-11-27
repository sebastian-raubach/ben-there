package baz.raubach.benthere.model;

public record Coordinate(
		Double longitude,
		Double latitude
)
{
	public String toOsrmString()
	{
		return longitude + "," + latitude;
	}
}