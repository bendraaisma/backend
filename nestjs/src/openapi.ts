import type { INestApplication } from '@nestjs/common';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';

export function configureOpenApi(app: INestApplication): void {
  const config = new DocumentBuilder()
    .setOpenAPIVersion('3.1.0')
    .setTitle('Showcase Product Catalogue API')
    .setVersion('1.2.0')
    .setDescription(
      'The common, unauthenticated, read-only catalogue API. Search and category filtering are performed by clients.',
    )
    .addServer('/')
    .build();
  const document = SwaggerModule.createDocument(app, config);
  if (document.components?.schemas) {
    document.components.schemas = Object.fromEntries(
      Object.entries(document.components.schemas).sort(([a], [b]) =>
        a.localeCompare(b),
      ),
    );
  }
  SwaggerModule.setup('docs', app, document, { jsonDocumentUrl: 'openapi.json' });
}
