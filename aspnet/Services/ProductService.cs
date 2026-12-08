using AspNetBackend.Data;
using AspNetBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AspNetBackend.Services;

public sealed class ProductService(ProductDbContext dbContext) : IProductService
{
    public async Task<IReadOnlyList<ProductResponse>> GetAllAsync(
        CancellationToken cancellationToken)
    {
        return await dbContext.Products
            .AsNoTracking()
            .Include(product => product.Category)
            .OrderBy(product => product.Id)
            .Select(product => new ProductResponse(
                product.Id,
                product.Title,
                product.Price,
                product.Description,
                product.Category.Name,
                product.Image,
                new ProductRatingResponse(product.RatingRate, product.RatingCount)))
            .ToListAsync(cancellationToken);
    }
}
