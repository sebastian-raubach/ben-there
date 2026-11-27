package baz.raubach.benthere.binding;

import com.google.gson.Gson;
import org.jooq.*;

public class StringArrayBinding implements Converter<JSON, String[]>
{
	private static final Gson GSON = new Gson();

	@Override
	public String[] from(JSON databaseObject)
	{
		if (databaseObject == null || databaseObject.data() == null)
		{
			return null;
		}
		return GSON.fromJson(databaseObject.data(), String[].class);
	}

	@Override
	public JSON to(String[] userObject)
	{
		if (userObject == null)
		{
			return null;
		}
		return JSON.valueOf(GSON.toJson(userObject));
	}

	@Override
	public Class<JSON> fromType()
	{
		return JSON.class;
	}

	@Override
	public Class<String[]> toType()
	{
		return String[].class;
	}
}
