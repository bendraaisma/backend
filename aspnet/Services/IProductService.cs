using Tech.Draaisma.Contracts;

namespace Tech.Draaisma.Services;

public interface IProductService
{
    Task<IReadOnlyList<Product>> GetAllAsync(
        CancellationToken cancellationToken);
}
