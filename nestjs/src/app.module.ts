import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { databaseOptions } from './database/database-options.js';
import { ProductsModule } from './products/products.module.js';
import { DocumentationController } from './documentation.controller.js';

@Module({
  imports: [TypeOrmModule.forRoot(databaseOptions), ProductsModule],
  controllers: [DocumentationController],
})
export class AppModule {}
