package baz.raubach.benthere.resource;

import baz.raubach.benthere.*;
import baz.raubach.benthere.codegen.tables.pojos.ViewHill;
import baz.raubach.benthere.model.*;
import baz.raubach.benthere.pojo.DistanceRequest;
import baz.raubach.benthere.util.CollectionUtils;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.jooq.DSLContext;

import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import static baz.raubach.benthere.codegen.tables.ViewHill.VIEW_HILL;

@Path("distance")
public class DistanceResource
{
	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@Consumes(MediaType.APPLICATION_JSON)
	public TableResponse postDistance(DistanceRequest request)
			throws SQLException
	{
		if (request == null || request.getOrigin() == null || request.getOrigin().latitude() == null || request.getOrigin().longitude() == null)
			throw new BadRequestException();

		try (Connection conn = Database.getConnection())
		{
			DSLContext context = Database.getContext(conn);

			List<ViewHill> hills;

			if (CollectionUtils.isEmpty(request.getHillIds()))
				hills = context.selectFrom(VIEW_HILL).fetchInto(ViewHill.class);
			else
				hills = context.selectFrom(VIEW_HILL).where(VIEW_HILL.HILL_ID.in(request.getHillIds())).fetchInto(ViewHill.class);

			List<Coordinate> coordinates = new ArrayList<>();
			coordinates.add(new Coordinate(request.getOrigin().longitude(), request.getOrigin().latitude()));

			hills.forEach(hill -> {
				coordinates.add(new Coordinate(hill.getLongitude(), hill.getLatitude()));
			});

			TableResponse response = ApplicationListener.OSRM_CLIENT.getTablePost(coordinates, List.of(0), IntStream.range(1, coordinates.size()).boxed().toList());
//			TableResponse response = ApplicationListener.OSRM_CLIENT.getTable(coordinates, List.of(0), IntStream.range(1, coordinates.size()).boxed().toList());

			return response;
		}
		catch (IOException e)
		{
			e.printStackTrace();
			Logger.getLogger("").severe(e.getMessage());
		}

		return null;
	}
}
