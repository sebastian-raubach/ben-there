package baz.raubach.benthere;

import baz.raubach.benthere.model.*;
import baz.raubach.benthere.watcher.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebListener;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

@WebListener
public class ApplicationListener implements ServletContextListener
{
	private static ScheduledExecutorService backgroundScheduler;
	public static OsrmClient OSRM_CLIENT;

	@Override
	public void contextInitialized(ServletContextEvent sce)
	{
		System.setProperty("org.jooq.no-logo", "true");
		System.setProperty("org.jooq.no-tips", "true");

		backgroundScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "BenThere scheduled task executor");
			t.setDaemon(true);
			return t;
		});

		// Load the properties file
		File propertiesFile = PropertyWatcher.initialize(null);
		// Then start watching it for changes
		new SingleFileWatcher(backgroundScheduler, propertiesFile.toPath(), () -> {
			PropertyWatcher.loadProperties(true);
		}, 5000).start();
	}
}
