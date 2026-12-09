namespace Tech.Draaisma.Models;

public sealed class Product
{
    public long Id { get; set; }

    public required string Title { get; set; }

    public decimal Price { get; set; }

    public string? Description { get; set; }

    public long CategoryId { get; set; }

    public required Category Category { get; set; }

    public string? Image { get; set; }

    public decimal? RatingRate { get; set; }

    public int RatingCount { get; set; }
}
