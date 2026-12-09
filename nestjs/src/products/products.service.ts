import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { Product } from './entities/product.entity.js';

@Injectable()
export class ProductsService {
  constructor(
    @InjectRepository(Product)
    private readonly productsRepository: Repository<Product>,
  ) {}

  async getAll() {
    const products = await this.productsRepository.find({
      relations: { category: true },
      order: { id: 'ASC' },
    });

    return products.map((product) => ({
      id: product.id,
      title: product.title,
      price: product.price,
      description: product.description,
      category: product.category.name,
      image: product.image,
      rating: {
        rate: product.ratingRate,
        count: product.ratingCount,
      },
    }));
  }
}
