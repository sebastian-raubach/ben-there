package baz.raubach.benthere;

import baz.raubach.benthere.codegen.BenThere;
import baz.raubach.benthere.util.*;
import org.jooq.*;
import org.jooq.conf.*;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;

import java.io.*;
import java.io.File;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.TimeZone;
import java.util.logging.*;

/**
 * @author Sebastian Raubach
 */
public class Database
{
	private static String databaseServer;
	private static String databaseName;
	private static String databasePort;
	private static String username;
	private static String password;

	private static final String utc = TimeZone.getDefault().getID();

	private static Settings GLOBAL_SETTINGS;

	public static boolean check(String databaseServer, String databaseName, String databasePort, String username, String password)
	{
		String oldDbServer = Database.databaseServer;
		String oldDbName = Database.databaseName;
		String oldDbPort = Database.databasePort;
		String oldUsername = Database.username;
		String oldPassword = Database.password;

		Database.databaseServer = databaseServer;
		Database.databaseName = databaseName;
		Database.databasePort = databasePort;
		Database.username = username;
		Database.password = password;

		GLOBAL_SETTINGS = new Settings()
				.withQueryTimeout(600)
				.withRenderMapping(new RenderMapping()
						.withSchemata(
								new MappedSchema().withInput(BenThere.BEN_THERE.getQualifiedName().first())
												  .withOutput(databaseName)));

		try
		{
			// The newInstance() call is a work around for some
			// broken Java implementations
			Class.forName("com.mysql.cj.jdbc.Driver").getDeclaredConstructor().newInstance();
		}
		catch (Exception ex)
		{
			// handle the error
		}

		try (Connection conn = getConnection())
		{
			Database.getContext(conn);
			return true;
		}
		catch (SQLException e)
		{
			e.printStackTrace();
			Logger.getLogger("").severe(e.getLocalizedMessage());
			return false;
		}
		finally
		{
			Database.databaseServer = oldDbServer;
			Database.databaseName = oldDbName;
			Database.databasePort = oldDbPort;
			Database.username = oldUsername;
			Database.password = oldPassword;
		}
	}

	public static void init(String databaseServer, String databaseName, String databasePort, String username, String password, boolean initAndUpdate)
	{
		Database.databaseServer = databaseServer;
		Database.databaseName = databaseName;
		Database.databasePort = databasePort;
		Database.username = username;
		Database.password = password;

		Logger.getLogger("").info("Attempting database init: " + databaseServer + " " + databaseName);

		try
		{
			// The newInstance() call is a work around for some
			// broken Java implementations
			Class.forName("com.mysql.cj.jdbc.Driver").getDeclaredConstructor().newInstance();
		}
		catch (Exception ex)
		{
			// handle the error
		}

		GLOBAL_SETTINGS = new Settings()
				.withQueryTimeout(600)
				.withRenderMapping(new RenderMapping()
						.withSchemata(
								new MappedSchema().withInput(BenThere.BEN_THERE.getQualifiedName().first())
												  .withOutput(databaseName)));

		// Get an initial connection to try if it works. Attempt a connection 10 times before failing
		int attemptCount = 6;
		boolean connectionSuccessful = false;
		for (int attempt = 0; attempt < attemptCount; attempt++)
		{
			try (Connection conn = getConnection())
			{
				Database.getContext(conn);
				connectionSuccessful = true;
				break;
			}
			catch (SQLException e)
			{
				e.printStackTrace();
				Logger.getLogger("").severe(e.getLocalizedMessage());

				// If the attempt fails, wait 5 seconds before the next one
				try
				{
					Thread.sleep(5000);
				}
				catch (InterruptedException ex)
				{
					ex.printStackTrace();
				}
			}
		}

		if (!connectionSuccessful)
		{
			Logger.getLogger("").severe("Unable to connect to database after 10 attempts. Exiting.");
			return;
		}

		if (initAndUpdate)
		{
			boolean databaseExists = true;
			// Check if the germinatebase table exists
			try (Connection conn = getConnection();
				 PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(1) AS count FROM information_schema.tables WHERE table_schema = ? AND table_name = ?"))
			{
				stmt.setString(1, databaseName);
				stmt.setString(2, "germinatebase");
				ResultSet rs = stmt.executeQuery();

				while (rs.next())
					databaseExists = rs.getInt("count") > 0;

				rs.close();
			}
			catch (SQLException e)
			{
				e.printStackTrace();
			}

			if (!databaseExists)
			{
				// Set up the database initially
				try
				{
					URL url = Database.class.getClassLoader().getResource("jhi/germinate/server/util/database/init/db_setup.sql");

					if (url != null)
					{
						Logger.getLogger("").log(Level.INFO, "RUNNING DATABASE CREATION SCRIPT!");
						executeFile(new File(url.toURI()));
					}
					else
					{
						throw new IOException("Setup SQL file not found!");
					}
				}
				catch (IOException | URISyntaxException e)
				{
					e.printStackTrace();
				}
			}
			else
			{
				Logger.getLogger("").log(Level.INFO, "DATABASE EXISTS, NO NEED TO CREATE IT!");
			}

			// Convert the database to UTF-8
			try (Connection conn = getConnection())
			{
				DSLContext context = Database.getContext(conn);
				context.execute("ALTER DATABASE `" + databaseName + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
			}
			catch (SQLException | DataAccessException e)
			{
				e.printStackTrace();
				Logger.getLogger("").severe(e.getLocalizedMessage());
			}

			// Then create all views and stored procedures
			try
			{
				URL url = Database.class.getClassLoader().getResource("jhi/germinate/server/util/database/init/views_procedures.sql");

				if (url != null)
				{
					Logger.getLogger("").log(Level.INFO, "RUNNING VIEW/PROCEDURE CREATION SCRIPT!");
					executeFile(new File(url.toURI()));
				}
				else
				{
					throw new IOException("View/procedure SQL file not found!");
				}
			}
			catch (IOException | URISyntaxException e)
			{
				e.printStackTrace();
			}
		}
	}


	/**
	 * Executes an .sql file against the database
	 *
	 * @param sqlFile The file to execute
	 */
	private static void executeFile(File sqlFile)
	{
		try (Connection conn = getConnection();
			 BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(sqlFile), StandardCharsets.UTF_8)))
		{
			ScriptRunner runner = new ScriptRunner(conn, true, true);
			runner.runScript(br);
		}
		catch (SQLException | IOException e)
		{
			e.printStackTrace();
		}
	}

	/**
	 * Creates and returns the database connection string
	 *
	 * @param allowStreaming Should streaming of results be allowed?
	 * @return
	 */
	private static String getDatabaseUrl(boolean allowStreaming)
	{
		return "jdbc:mysql://"
				+ databaseServer
				+ ":"
				+ (StringUtils.isEmptyOrQuotes(databasePort) ? "3306" : databasePort)
				+ "/"
				+ databaseName
				+ "?allowMultiQueries=true&useUnicode=yes&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&autoReconnect=true&serverTimezone="
				+ utc
				+ (allowStreaming ? "&useCursorFetch=true" : "");
	}

	/**
	 * Get a database connection
	 *
	 * @return The {@link Connection} to the database
	 * @throws SQLException thrown if the database interaction fails
	 */
	public static Connection getConnection()
			throws SQLException
	{
		return getConnection(false);
	}

	/**
	 * Get a database connection
	 *
	 * @param allowStreaming Should streaming of results be allowed?
	 * @return The {@link Connection} to the database
	 * @throws SQLException thrown if the database interaction fails
	 */
	public static Connection getConnection(boolean allowStreaming)
			throws SQLException
	{
		return DriverManager.getConnection(getDatabaseUrl(allowStreaming), username, password);
	}

	/**
	 * Gets the {@link DSLContext} based on the given connection. This allows jOOQ queries.
	 *
	 * @param connection The active {@link Connection}
	 * @return The {@link DSLContext} based on the given connection.
	 */
	public static DSLContext getContext(Connection connection)
	{
		return DSL.using(connection, SQLDialect.MYSQL, GLOBAL_SETTINGS);
	}
}