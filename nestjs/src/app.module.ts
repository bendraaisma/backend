import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { databaseOptions } from './database/database-options.js';
import { ProductsModule } from './products/products.module.js';

@Module({
  imports: [TypeOrmModule.forRoot(databaseOptions), ProductsModule],
})
export class AppModule {}
