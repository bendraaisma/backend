import { INestApplication } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { getRepositoryToken } from '@nestjs/typeorm';
import { App } from 'supertest/types.js';
import request from 'supertest';
import { Repository } from 'typeorm';
import { Category } from '../src/products/entities/category.entity.js';
import { Product } from '../src/products/entities/product.entity.js';
import { AppModule } from '../src/app.module.js';
import { configureOpenApi } from '../src/openapi.js';
import { writeFileSync } from 'node:fs';

describe('Products API (e2e)', () => {
  let app: INestApplication<App>;

  beforeAll(async () => {
    const moduleFixture: TestingModule = await Test.createTestingModule({
      imports: [AppModule],
    }).compile();

    app = moduleFixture.createNestApplication();
    configureOpenApi(app);
    await app.init();

    const categories = moduleFixture.get<Repository<Category>>(
      getRepositoryToken(Category),
    );
    const products = moduleFixture.get<Repository<Product>>(
      getRepositoryToken(Product),
    );
    const category = await categories.save({
      id: 1,
      name: "men's clothing",
    });

    await products.save([
      {
        id: 2,
        title: 'Second test product',
        price: 22.3,
        description: 'Second product.',
        category,
        image: 'https://example.com/second.png',
        ratingRate: 4.1,
        ratingCount: 259,
      },
      {
        id: 1,
        title: 'First test product',
        price: 109.95,
        description: 'First product.',
        category,
        image: 'https://example.com/first.png',
        ratingRate: 3.9,
        ratingCount: 120,
      },
    ]);
  });

  afterAll(async () => {
    await app.close();
  });

  it('returns products in ID order with the shared response shape', async () => {
    await request(app.getHttpServer())
      .get('/api/products')
      .expect(200)
      .expect([
        {
          id: 1,
          title: 'First test product',
          price: 109.95,
          description: 'First product.',
          category: "men's clothing",
          image: 'https://example.com/first.png',
          rating: { rate: 3.9, count: 120 },
        },
        {
          id: 2,
          title: 'Second test product',
          price: 22.3,
          description: 'Second product.',
          category: "men's clothing",
          image: 'https://example.com/second.png',
          rating: { rate: 4.1, count: 259 },
        },
      ]);
  });

  it('rejects writes to the read-only products endpoint', async () => {
    await request(app.getHttpServer())
      .post('/api/products')
      .send({})
      .expect(405);
  });

  it('serves the generated contract and Swagger UI', async () => {
    await request(app.getHttpServer()).get('/').expect(302).expect('Location', '/docs');
    const response = await request(app.getHttpServer()).get('/openapi.json').expect(200);
    expect(response.body.info.title).toBe('Showcase Product Catalogue API');
    expect(response.body.paths['/api/products'].get.operationId).toBe('listProducts');
    expect(Object.keys(response.body.components.schemas)).toEqual(['Product', 'Rating']);
    await request(app.getHttpServer()).get('/docs').expect(200);
    writeFileSync('openapi.generated.json', JSON.stringify(response.body));
  });
});
