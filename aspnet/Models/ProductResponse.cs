namespace AspNetBackend.Models;

/// <summary>A product returned by the product catalogue API.</summary>
public sealed record ProductResponse(
    long Id,
    string Title,
    decimal Price,
    string? Description,
    string Category,
    string? Image,
    ProductRatingResponse Rating);
