package baz.raubach.benthere;

import baz.raubach.benthere.model.Coordinate;
import com.google.gson.*;

public final class GsonConfig
{

	private GsonConfig()
	{
	}

	public static Gson create()
	{

		JsonDeserializer<Coordinate> coordinateDeserializer =
				(json, type, context) -> {

					JsonArray array = json.getAsJsonArray();

					if (array.size() < 2)
					{
						throw new JsonParseException(
								"Invalid coordinate array"
						);
					}

					return new Coordinate(
							array.get(0).getAsDouble(),
							array.get(1).getAsDouble()
					);
				};

		JsonSerializer<Coordinate> coordinateSerializer =
				(coordinate, type, context) -> {

					JsonArray array = new JsonArray();

					array.add(coordinate.longitude());
					array.add(coordinate.latitude());

					return array;
				};

		return new GsonBuilder()
				.setFieldNamingPolicy(
						FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES
				)
				.registerTypeAdapter(
						Coordinate.class,
						coordinateDeserializer
				)
				.registerTypeAdapter(
						Coordinate.class,
						coordinateSerializer
				)
				.create();
	}
}