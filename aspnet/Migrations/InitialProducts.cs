using AspNetBackend.Data;
using Microsoft.EntityFrameworkCore.Infrastructure;
using Microsoft.EntityFrameworkCore.Migrations;

namespace AspNetBackend.Migrations;

[DbContext(typeof(ProductDbContext))]
[Migration("20261207210000_InitialProducts")]
public sealed class InitialProducts : Migration
{
    protected override void Up(MigrationBuilder migrationBuilder)
    {
        migrationBuilder.Sql(ReadCatalogSql());
    }

    protected override void Down(MigrationBuilder migrationBuilder)
    {
        migrationBuilder.Sql(
            """
            DROP TABLE IF EXISTS aspnet.products;
            DROP TABLE IF EXISTS aspnet.categories;
            DROP SCHEMA IF EXISTS aspnet;
            """);
    }

    private static string ReadCatalogSql()
    {
        const string resourceName =
            "AspNetBackend.Migrations.InitialProducts.sql";
        var assembly = typeof(InitialProducts).Assembly;
        using var stream = assembly.GetManifestResourceStream(resourceName)
            ?? throw new InvalidOperationException(
                $"Embedded migration resource '{resourceName}' was not found.");
        using var reader = new StreamReader(stream);
        return reader.ReadToEnd();
    }
}
