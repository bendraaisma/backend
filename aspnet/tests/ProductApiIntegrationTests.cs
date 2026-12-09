using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using Tech.Draaisma.Data;
using Tech.Draaisma.Models;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.AspNetCore.TestHost;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Infrastructure;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using Xunit;

namespace Tech.Draaisma.IntegrationTests;

public sealed class ProductApiIntegrationTests(SqliteApiFixture fixture)
    : IClassFixture<SqliteApiFixture>
{
    [Fact]
    public async Task GetProducts_ReturnsProductsInIdOrderWithExpectedShape()
    {
        using var response = await fixture.Client.GetAsync("/api/products");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal("application/json", response.Content.Headers.ContentType?.MediaType);

        using var document = JsonDocument.Parse(
            await response.Content.ReadAsStringAsync());
        var products = document.RootElement;

        Assert.Equal(2, products.GetArrayLength());
        Assert.Equal(
            new long[] { 1, 2 },
            products.EnumerateArray()
                .Select(product => product.GetProperty("id").GetInt64())
                .ToArray());

        var firstProduct = products[0];
        Assert.Equal(
            "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops",
            firstProduct.GetProperty("title").GetString());
        Assert.Equal(109.95m, firstProduct.GetProperty("price").GetDecimal());
        Assert.Equal("men's clothing", firstProduct.GetProperty("category").GetString());
        Assert.Equal(
            "81fPKd-2AYL._AC_SL1500_t.png",
            firstProduct.GetProperty("image").GetString());
        Assert.Equal(
            3.9m,
            firstProduct.GetProperty("rating").GetProperty("rate").GetDecimal());
        Assert.Equal(
            120,
            firstProduct.GetProperty("rating").GetProperty("count").GetInt32());
    }

    [Fact]
    public async Task ProductsEndpoint_RejectsWrites()
    {
        using var response = await fixture.Client.PostAsJsonAsync("/api/products", new { });

        Assert.Equal(HttpStatusCode.MethodNotAllowed, response.StatusCode);
    }
}

public sealed class SqliteApiFixture : IAsyncLifetime
{
    private readonly SqliteConnection _connection = new("Data Source=:memory:");

    private WebApplicationFactory<Program>? _factory;

    public HttpClient Client { get; private set; } = null!;

    public async Task InitializeAsync()
    {
        await _connection.OpenAsync();
        _factory = new TestApplicationFactory(_connection);
        Client = _factory.CreateClient();

        await using var scope = _factory.Services.CreateAsyncScope();
        var dbContext = scope.ServiceProvider.GetRequiredService<ProductDbContext>();
        await dbContext.Database.EnsureCreatedAsync();

        var category = new Category { Id = 1, Name = "men's clothing" };
        dbContext.Categories.Add(category);
        dbContext.Products.AddRange(
            CreateProduct(
                id: 2,
                title: "Mens Casual Premium Slim Fit T-Shirts ",
                price: 22.30m,
                description: "Second product.",
                category: category,
                ratingRate: 4.1m,
                ratingCount: 259),
            CreateProduct(
                id: 1,
                title: "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops",
                price: 109.95m,
                description: (
                    "Your perfect pack for everyday use and walks in the forest. " +
                    "Stash your laptop (up to 15 inches) in the padded sleeve, your everyday"
                ),
                category: category,
                ratingRate: 3.9m,
                ratingCount: 120));
        await dbContext.SaveChangesAsync();
    }

    public async Task DisposeAsync()
    {
        Client.Dispose();

        if (_factory is not null)
        {
            await _factory.DisposeAsync();
        }

        await _connection.DisposeAsync();
    }

    private static Product CreateProduct(
        long id,
        string title,
        decimal price,
        string description,
        Category category,
        decimal ratingRate,
        int ratingCount)
    {
        return new Product
        {
            Id = id,
            Title = title,
            Price = price,
            Description = description,
            CategoryId = category.Id,
            Category = category,
            Image = id == 1
                ? "81fPKd-2AYL._AC_SL1500_t.png"
                : "71-3HjGNDUL._AC_SY879._SX._UX._SY._UY_t.png",
            RatingRate = ratingRate,
            RatingCount = ratingCount,
        };
    }

    private sealed class TestApplicationFactory(SqliteConnection connection)
        : WebApplicationFactory<Program>
    {
        protected override void ConfigureWebHost(IWebHostBuilder builder)
        {
            builder.UseEnvironment("Testing");
            builder.UseContentRoot(
                Path.GetDirectoryName(typeof(Program).Assembly.Location)!);
            builder.ConfigureTestServices(services =>
            {
                services.RemoveAll<DbContextOptions<ProductDbContext>>();
                services.RemoveAll<IDbContextOptionsConfiguration<ProductDbContext>>();
                services.AddDbContext<ProductDbContext>(options =>
                    options.UseSqlite(connection));
            });
        }
    }
}
