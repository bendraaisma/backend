using Tech.Draaisma.Models;

namespace Tech.Draaisma.Services;

public interface IProductService
{
    Task<IReadOnlyList<ProductResponse>> GetAllAsync(
        CancellationToken cancellationToken);
}
