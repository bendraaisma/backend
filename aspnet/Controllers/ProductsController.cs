using Tech.Draaisma.Contracts;
using Tech.Draaisma.Services;
using Microsoft.AspNetCore.Mvc;

namespace Tech.Draaisma.Controllers;

[ApiController]
[Route("api/products")]
public sealed class ProductsController(IProductService productService) : ControllerBase
{
    /// <summary>Gets the complete product catalogue in ID order.</summary>
    [HttpGet(Name = "listProducts")]
    [EndpointSummary("List products")]
    [EndpointDescription("Returns the complete catalogue in ascending product ID order.")]
    [ProducesResponseType(typeof(IReadOnlyList<Product>), StatusCodes.Status200OK)]
    public async Task<ActionResult<IReadOnlyList<Product>>> Get(
        CancellationToken cancellationToken)
    {
        var products = await productService.GetAllAsync(cancellationToken);
        return Ok(products);
    }
}
