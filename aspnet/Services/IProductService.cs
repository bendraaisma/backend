using AspNetBackend.Models;

namespace AspNetBackend.Services;

public interface IProductService
{
    Task<IReadOnlyList<ProductResponse>> GetAllAsync(
        CancellationToken cancellationToken);
}
