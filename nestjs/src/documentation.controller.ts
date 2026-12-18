import { Controller, Get, Redirect } from '@nestjs/common';
import { ApiExcludeController } from '@nestjs/swagger';

@ApiExcludeController()
@Controller()
export class DocumentationController {
  @Get()
  @Redirect('/docs', 302)
  redirectToDocumentation(): void {}
}
