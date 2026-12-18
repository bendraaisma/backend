using Microsoft.AspNetCore.Mvc;

namespace Tech.Draaisma.Controllers;

[ApiExplorerSettings(IgnoreApi = true)]
public sealed class DocumentationController : ControllerBase
{
    [HttpGet("/")]
    public IActionResult Index() => Redirect("/docs");
}
