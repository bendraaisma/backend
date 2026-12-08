using AspNetBackend.Models;
using AspNetBackend.Services;
using Microsoft.AspNetCore.Mvc;

namespace AspNetBackend.Controllers;

[ApiController]
[Route("api/products")]
public sealed class ProductsController(IProductService productService) : ControllerBase
{
    /// <summary>Gets the complete product catalogue in ID order.</summary>
    [HttpGet(Name = "GetProducts")]
    [EndpointSummary("Get all products")]
    [EndpointDescription("Returns the seeded product catalogue with category and rating details.")]
    [ProducesResponseType(typeof(IReadOnlyList<ProductResponse>), StatusCodes.Status200OK)]
    public async Task<ActionResult<IReadOnlyList<ProductResponse>>> Get(
        CancellationToken cancellationToken)
    {
        var products = await productService.GetAllAsync(cancellationToken);
        return Ok(products);
    }
}
