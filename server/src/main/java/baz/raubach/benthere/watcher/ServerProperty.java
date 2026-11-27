package baz.raubach.benthere.watcher;

import lombok.Getter;

/**
 * @author Sebastian Raubach
 */
@Getter
public enum ServerProperty
{
	DATABASE_SERVER("database.server", null, true),
	DATABASE_NAME("database.name", null, true),
	DATABASE_USERNAME("database.username", null, true),
	DATABASE_PASSWORD("database.password", null, false),
	DATABASE_PORT("database.port", null, false),
	OSRM_URL("osrm.url", null, true),
	DATA_DIRECTORY_EXTERNAL("data.directory.external", "/data/benthere", true);

	String  key;
	String  defaultValue;
	boolean required;

	ServerProperty(String key, String defaultValue, boolean required)
	{
		this.key = key;
		this.defaultValue = defaultValue;
		this.required = required;
	}

}
