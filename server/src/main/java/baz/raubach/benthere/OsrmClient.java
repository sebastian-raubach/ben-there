package baz.raubach.benthere;

import baz.raubach.benthere.model.*;
import com.google.gson.Gson;
import okhttp3.*;

import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.*;

public class OsrmClient
{
	private static final MediaType JSON =
			MediaType.get("application/json; charset=utf-8");

	private final OkHttpClient httpClient;
	private final Gson         gson;
	private final String       baseUrl;

	private record TablePostBody(
			double[][] coordinates,
			List<Integer> sources,
			List<Integer> destinations,
			List<String> annotations
	)
	{
	}

	public OsrmClient(String baseUrl)
	{

		this.baseUrl = Objects.requireNonNull(baseUrl)
							  .replaceAll("/+$", "");

		this.gson = GsonConfig.create();

		this.httpClient = new OkHttpClient.Builder()
				.connectTimeout(Duration.ofSeconds(10))
				.readTimeout(Duration.ofSeconds(60))
				.writeTimeout(Duration.ofSeconds(10))
				.build();
	}

	private String coordinatesToPath(
			List<Coordinate> coordinates
	)
	{

		if (coordinates == null || coordinates.size() < 2)
		{
			throw new IllegalArgumentException(
					"At least two coordinates are required"
			);
		}

		return coordinates.stream()
						  .map(Coordinate::toOsrmString)
						  .collect(Collectors.joining(";"));
	}

	private <T> T execute(
			HttpUrl url,
			Class<T> responseType
	)
			throws IOException
	{

		Request request = new Request.Builder()
				.url(url)
				.get()
				.build();

		try (Response response =
					 httpClient.newCall(request).execute())
		{

			if (!response.isSuccessful())
			{
				throw new IOException(
						"OSRM HTTP error: " + response.code()
				);
			}

			ResponseBody body = response.body();

			if (body == null)
			{
				throw new IOException("Empty OSRM response");
			}

			T result = gson.fromJson(
					body.charStream(),
					responseType
			);

			if (result == null)
			{
				throw new IOException("Invalid OSRM response");
			}

			return result;
		}
	}

	private void validateResponse(
			String code,
			String message
	)
	{

		if (!"Ok".equals(code))
		{
			throw new OsrmException(
					message != null ? message : "OSRM request failed",
					code
			);
		}
	}

	// -----------------------------------------
	// ROUTE API
	// -----------------------------------------

	public RouteResponse getRoute(
			List<Coordinate> coordinates
	)
			throws IOException
	{

		return getRoute(
				coordinates,
				false,
				false
		);
	}

	public RouteResponse getRoute(
			List<Coordinate> coordinates,
			boolean steps,
			boolean annotations
	)
			throws IOException
	{

		String path = coordinatesToPath(coordinates);

		HttpUrl url = Objects.requireNonNull(
									 HttpUrl.parse(
											 baseUrl + "/route/v1/driving/" + path
									 )
							 ).newBuilder()
							 .addQueryParameter("overview", "full")
							 .addQueryParameter("geometries", "geojson")
							 .addQueryParameter("steps", String.valueOf(steps))
							 .addQueryParameter(
									 "annotations",
									 String.valueOf(annotations)
							 )
							 .build();

		RouteResponse response = execute(
				url,
				RouteResponse.class
		);

		validateResponse(response.code(), response.message());

		return response;
	}

	// -----------------------------------------
	// TABLE API
	// -----------------------------------------

	/**
	 * Uses coordinate 0 as the source and every
	 * remaining coordinate as a destination.
	 */
	public TableResponse getTable(
			List<Coordinate> coordinates
	)
			throws IOException
	{

		List<Integer> destinations =
				IntStream.range(1, coordinates.size())
						 .boxed()
						 .toList();

		return getTable(
				coordinates,
				List.of(0),
				destinations
		);
	}

	/**
	 * Allows explicit selection of sources and destinations.
	 */
	public TableResponse getTable(
			List<Coordinate> coordinates,
			List<Integer> sources,
			List<Integer> destinations
	)
			throws IOException
	{

		String path = coordinatesToPath(coordinates);

		if (sources == null || sources.isEmpty())
		{
			throw new IllegalArgumentException(
					"At least one source is required"
			);
		}

		if (destinations == null || destinations.isEmpty())
		{
			throw new IllegalArgumentException(
					"At least one destination is required"
			);
		}

		validateIndexes(sources, coordinates.size());
		validateIndexes(destinations, coordinates.size());

		String sourceIndexes = sources.stream()
									  .map(String::valueOf)
									  .collect(Collectors.joining(";"));

		String destinationIndexes = destinations.stream()
												.map(String::valueOf)
												.collect(Collectors.joining(";"));

		HttpUrl url = Objects.requireNonNull(
									 HttpUrl.parse(
											 baseUrl + "/table/v1/driving/" + path
									 )
							 ).newBuilder()
							 .addQueryParameter("sources", sourceIndexes)
							 .addQueryParameter("destinations", destinationIndexes)
							 .addQueryParameter(
									 "annotations",
									 "distance,duration"
							 )
							 .build();

		TableResponse response = execute(
				url,
				TableResponse.class
		);

		validateResponse(response.code(), response.message());

		return response;
	}

	private void validateIndexes(
			List<Integer> indexes,
			int coordinateCount
	)
	{

		for (Integer index : indexes)
		{

			if (index == null ||
					index < 0 ||
					index >= coordinateCount)
			{

				throw new IllegalArgumentException(
						"Invalid coordinate index: " + index
				);
			}
		}
	}

	private <T> T executeRequest(
			Request request,
			Class<T> responseType
	)
			throws IOException
	{

		try (Response response = httpClient.newCall(request).execute())
		{

			if (!response.isSuccessful())
			{
				if (response.body() != null)
					Logger.getLogger("").severe(response.body().string());
				throw new IOException(
						"OSRM HTTP error: " + response.code()
				);
			}

			ResponseBody body = response.body();

			if (body == null)
			{
				throw new IOException("Empty OSRM response");
			}

			T result = gson.fromJson(
					body.charStream(),
					responseType
			);

			if (result == null)
			{
				Logger.getLogger("").severe(response.body().string());
				throw new IOException("Invalid OSRM response");
			}

			return result;
		}
	}

	public TableResponse getTablePost(
			List<Coordinate> coordinates,
			List<Integer> sources,
			List<Integer> destinations
	)
			throws IOException
	{

		if (coordinates == null || coordinates.size() < 2)
		{
			throw new IllegalArgumentException(
					"At least two coordinates are required"
			);
		}

		if (sources == null || sources.isEmpty())
		{
			throw new IllegalArgumentException(
					"At least one source is required"
			);
		}

		if (destinations == null || destinations.isEmpty())
		{
			throw new IllegalArgumentException(
					"At least one destination is required"
			);
		}

		validateIndexes(sources, coordinates.size());
		validateIndexes(destinations, coordinates.size());

		double[][] coordsArray = new double[coordinates.size()][2];
		for (int i = 0; i < coordinates.size(); i++)
		{
			Coordinate c = coordinates.get(i);
			// OSRM expects [longitude, latitude]
			String[] parts = c.toOsrmString().split(",");
			coordsArray[i][0] = Double.parseDouble(parts[0]);
			coordsArray[i][1] = Double.parseDouble(parts[1]);
		}

		TablePostBody payload = new TablePostBody(
				coordsArray,
				sources,
				destinations,
				List.of("distance", "duration")
		);

		RequestBody requestBody = RequestBody.create(
				gson.toJson(payload),
				JSON
		);

		HttpUrl url = Objects.requireNonNull(
									 HttpUrl.parse(baseUrl + "/table/v1/driving")
							 )
							 .newBuilder()
							 .build();

		Request request = new Request.Builder()
				.url(url)
				.post(requestBody)
				.build();

		TableResponse response = executeRequest(
				request,
				TableResponse.class
		);

		validateResponse(response.code(), response.message());

		return response;
	}
}