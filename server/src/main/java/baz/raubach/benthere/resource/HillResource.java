package baz.raubach.benthere.resource;

import baz.raubach.benthere.Database;
import baz.raubach.benthere.codegen.tables.pojos.ViewHill;
import baz.raubach.benthere.codegen.tables.records.ViewHillRecord;
import baz.raubach.benthere.jooq.BTDSL;
import baz.raubach.benthere.pojo.HillRequest;
import baz.raubach.benthere.util.StringUtils;
import jakarta.ws.rs.*;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import org.jooq.*;

import java.sql.*;
import java.util.List;

import static baz.raubach.benthere.codegen.tables.ViewHill.VIEW_HILL;

@Path("hill")
public class HillResource
{
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public List<ViewHill> getHills()
			throws SQLException
	{
		return getHills(null);
	}

	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@Consumes(MediaType.APPLICATION_JSON)
	public List<ViewHill> postHills(HillRequest request)
			throws SQLException
	{
		return getHills(request);
	}

	public static List<ViewHill> getHills(HillRequest request)
			throws SQLException
	{
		try (Connection conn = Database.getConnection())
		{
			DSLContext context = Database.getContext(conn);

			SelectWhereStep<ViewHillRecord> step = context.selectFrom(VIEW_HILL);

			if (request != null)
			{
				if (!StringUtils.isEmpty(request.getType()))
					step.where(BTDSL.jsonContains(request.getType(), VIEW_HILL.TYPES));
				if (!StringUtils.isEmpty(request.getName()))
					step.where(VIEW_HILL.HILL_NAME.contains(request.getName()));
				if (request.getIsNew() != null)
				{
					if (request.getIsNew())
						step.where(VIEW_HILL.ASCENTS.eq(0l));
					else
						step.where(VIEW_HILL.ASCENTS.gt(0l));
				}
				if (!StringUtils.isEmpty(request.getRegion()))
					step.where(VIEW_HILL.REGION.contains(request.getRegion()));
			}

			return step.fetchInto(ViewHill.class);
		}
	}
}
