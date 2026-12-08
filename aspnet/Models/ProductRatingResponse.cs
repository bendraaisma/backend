namespace AspNetBackend.Models;

/// <summary>Rating and review-count information for a product.</summary>
public sealed record ProductRatingResponse(decimal? Rate, int Count);
