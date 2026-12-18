using Tech.Draaisma.Data;
using Tech.Draaisma.Contracts;
using Tech.Draaisma.Services;
using Microsoft.EntityFrameworkCore;
using Microsoft.OpenApi;
using System.Text.Json.Nodes;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllers();
builder.Services.AddOpenApi(options =>
{
    options.OpenApiVersion = OpenApiSpecVersion.OpenApi3_1;
    options.AddSchemaTransformer((schema, context, _) =>
    {
        var type = Nullable.GetUnderlyingType(context.JsonTypeInfo.Type) ?? context.JsonTypeInfo.Type;
        if (type == typeof(Product) || type == typeof(Rating))
        {
            schema.AdditionalPropertiesAllowed = false;
        }
        else if (type == typeof(long) || type == typeof(int) || type == typeof(decimal))
        {
            schema.Type &= ~JsonSchemaType.String;
            schema.Pattern = null;
            if (type == typeof(decimal))
            {
                schema.Format = null;
            }
        }
        return Task.CompletedTask;
    });
    options.AddDocumentTransformer((document, _, _) =>
    {
        document.Info = new OpenApiInfo
        {
            Title = "Showcase Product Catalogue API",
            Version = "1.2.0",
            Description = "The common, unauthenticated, read-only catalogue API. Search and category filtering are performed by clients.",
        };
        document.Servers = [new OpenApiServer { Url = "/" }];
        return Task.CompletedTask;
    });
    options.AddOperationTransformer((operation, context, _) =>
    {
        if (context.Description.RelativePath == "api/products")
        {
            operation.Responses ??= new OpenApiResponses();
            if (operation.Responses.TryGetValue("200", out var success) && success.Content is not null)
            {
                success.Content.Remove("text/plain");
                if (success.Content.TryGetValue("application/json", out var json)
                    && json is OpenApiMediaType media)
                {
                    media.Example = JsonNode.Parse("""
                        [{"id":1,"title":"Example product","price":19.95,"description":"An example catalogue item.",
                          "category":"accessories","image":"example.png","rating":{"rate":4.5,"count":10}}]
                        """);
                }
            }
            operation.Responses["default"] = new OpenApiResponse
            {
                Description = "An unexpected server error. Error bodies vary by backend.",
            };
        }
        return Task.CompletedTask;
    });
});
builder.Services.AddProblemDetails();
builder.Services.AddDbContext<ProductDbContext>(options =>
    options.UseNpgsql(
        builder.Configuration.GetConnectionString("Products")));
builder.Services.AddScoped<IProductService, ProductService>();

var app = builder.Build();

app.UseExceptionHandler();
app.UseStatusCodePages();

app.MapOpenApi();
app.UseSwaggerUi(options =>
{
    options.Path = "/docs";
    options.DocumentPath = "/openapi/v1.json";
});

app.UseHttpsRedirection();
app.UseAuthorization();
app.MapControllers();

if (!app.Environment.IsEnvironment("Testing"))
{
    await using var scope = app.Services.CreateAsyncScope();
    var dbContext = scope.ServiceProvider.GetRequiredService<ProductDbContext>();
    await dbContext.Database.MigrateAsync();
}

await app.RunAsync();
