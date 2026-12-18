package tech.draaisma.products;

import java.net.URI;

import org.eclipse.microprofile.openapi.annotations.Operation;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

@Path("/")
public class DocumentationResource {
  @GET
  @Operation(hidden = true)
  public Response redirectToDocumentation() {
    return Response.status(Response.Status.FOUND).location(URI.create("/q/swagger-ui/")).build();
  }
}
