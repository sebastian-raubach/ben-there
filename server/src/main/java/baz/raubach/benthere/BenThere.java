package baz.raubach.benthere;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("/api/")
public class BenThere extends ResourceConfig
{
	public BenThere()
	{
		// Otherwise, just load the main stuff
		packages("baz.raubach.benthere");

		register(MultiPartFeature.class);
	}
}
