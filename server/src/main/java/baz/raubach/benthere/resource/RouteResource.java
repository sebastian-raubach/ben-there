package baz.raubach.benthere.resource;

import baz.raubach.benthere.ApplicationListener;
import baz.raubach.benthere.model.RouteResponse;
import baz.raubach.benthere.pojo.RouteRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

@Path("route")
public class RouteResource
{
	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@Consumes(MediaType.APPLICATION_JSON)
	public RouteResponse postRoute(RouteRequest request)
	{
		if (request == null || request.getOrigin() == null || request.getOrigin().latitude() == null || request.getOrigin().longitude() == null || request.getDestination() == null || request.getDestination().latitude() == null || request.getDestination().longitude() == null)
			throw new BadRequestException();

		try
		{
			return ApplicationListener.OSRM_CLIENT.getRoute(List.of(request.getOrigin(), request.getDestination()));
		}
		catch (IOException e)
		{
			e.printStackTrace();
			Logger.getLogger("").severe(e.getMessage());
		}

		return null;
	}
}
