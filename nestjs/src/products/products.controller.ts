import {
  All,
  Controller,
  Get,
  HttpCode,
  HttpStatus,
  MethodNotAllowedException,
} from '@nestjs/common';
import { ApiDefaultResponse, ApiExcludeEndpoint, ApiOkResponse, ApiOperation } from '@nestjs/swagger';
import { Product } from './product.js';
import { ProductsService } from './products.service.js';

@Controller('api/products')
export class ProductsController {
  constructor(private readonly productsService: ProductsService) {}

  @Get()
  @ApiOperation({
    operationId: 'listProducts',
    summary: 'List products',
    description: 'Returns the complete catalogue in ascending product ID order.',
  })
  @ApiOkResponse({
    type: Product,
    isArray: true,
    description: 'The catalogue, which may be empty.',
    example: [{
      id: 1,
      title: 'Example product',
      price: 19.95,
      description: 'An example catalogue item.',
      category: 'accessories',
      image: 'example.png',
      rating: { rate: 4.5, count: 10 },
    }],
  })
  @ApiDefaultResponse({ description: 'An unexpected server error. Error bodies vary by backend.' })
  getProducts() {
    return this.productsService.getAll();
  }

  @All()
  @ApiExcludeEndpoint()
  @HttpCode(HttpStatus.METHOD_NOT_ALLOWED)
  rejectUnsupportedMethods(): never {
    throw new MethodNotAllowedException();
  }
}
