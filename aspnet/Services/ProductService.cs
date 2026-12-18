using Tech.Draaisma.Data;
using Tech.Draaisma.Contracts;
using Microsoft.EntityFrameworkCore;

namespace Tech.Draaisma.Services;

public sealed class ProductService(ProductDbContext dbContext) : IProductService
{
    public async Task<IReadOnlyList<Product>> GetAllAsync(
        CancellationToken cancellationToken)
    {
        return await dbContext.Products
            .AsNoTracking()
            .Include(product => product.Category)
            .OrderBy(product => product.Id)
            .Select(product => new Product(
                product.Id,
                product.Title,
                product.Price,
                product.Description,
                product.Category.Name,
                product.Image,
                new Rating(product.RatingRate, product.RatingCount)))
            .ToListAsync(cancellationToken);
    }
}
