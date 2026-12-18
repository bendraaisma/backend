namespace Tech.Draaisma.Contracts;

/// <summary>A product returned by the product catalogue API.</summary>
public sealed record Product(
    long Id,
    string Title,
    decimal Price,
    string? Description,
    string Category,
    string? Image,
    Rating Rating);
