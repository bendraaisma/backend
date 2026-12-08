import {
  All,
  Controller,
  Get,
  HttpCode,
  HttpStatus,
  MethodNotAllowedException,
} from '@nestjs/common';
import { ProductsService } from './products.service.js';

@Controller('api/products')
export class ProductsController {
  constructor(private readonly productsService: ProductsService) {}

  @Get()
  getProducts() {
    return this.productsService.getAll();
  }

  @All()
  @HttpCode(HttpStatus.METHOD_NOT_ALLOWED)
  rejectUnsupportedMethods(): never {
    throw new MethodNotAllowedException();
  }
}
