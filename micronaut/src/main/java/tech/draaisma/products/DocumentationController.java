package tech.draaisma.products;

import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.swagger.v3.oas.annotations.Hidden;

@Controller("/")
@Hidden
public class DocumentationController {
  @Get
  public HttpResponse<?> redirectToDocumentation() {
    return HttpResponse.status(HttpStatus.FOUND)
        .header(HttpHeaders.LOCATION, "/swagger-ui/index.html");
  }
}
