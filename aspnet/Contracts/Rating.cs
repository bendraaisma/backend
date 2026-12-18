namespace Tech.Draaisma.Contracts;

/// <summary>Rating and review-count information for a product.</summary>
public sealed record Rating(decimal? Rate, int Count);
