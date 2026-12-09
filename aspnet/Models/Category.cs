namespace Tech.Draaisma.Models;

public sealed class Category
{
    public long Id { get; set; }

    public required string Name { get; set; }

    public ICollection<Product> Products { get; } = new List<Product>();
}
