import type { TypeOrmModuleOptions } from '@nestjs/typeorm';
import { Category } from '../products/entities/category.entity.js';
import { Product } from '../products/entities/product.entity.js';
import { InitialProducts1796604600000 } from './migrations/initial-products.js';

const entities = [Category, Product];

export const databaseOptions: TypeOrmModuleOptions =
  process.env.NODE_ENV === 'test'
    ? {
        type: 'sqljs',
        entities,
        synchronize: true,
        autoSave: false,
      }
    : {
        type: 'postgres',
        url:
          process.env.DATABASE_URL ??
          'postgresql://showcase:change-me@localhost:5432/showcase',
        entities,
        migrations: [InitialProducts1796604600000],
        migrationsRun: true,
        synchronize: false,
      };
