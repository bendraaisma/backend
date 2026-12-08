import {
  Column,
  Entity,
  JoinColumn,
  ManyToOne,
  PrimaryColumn,
  ValueTransformer,
} from 'typeorm';
import { Category } from './category.entity.js';

const schema = process.env.NODE_ENV === 'test' ? undefined : 'nestjs';

const numericTransformer: ValueTransformer = {
  to: (value: number) => value,
  from: (value: string | number) => Number(value),
};

@Entity({ name: 'products', schema })
export class Product {
  @PrimaryColumn({ type: 'integer' })
  id!: number;

  @Column({ type: 'varchar', length: 255 })
  title!: string;

  @Column({
    type: 'numeric',
    precision: 12,
    scale: 2,
    transformer: numericTransformer,
  })
  price!: number;

  @Column({ type: 'text' })
  description!: string;

  @ManyToOne(() => Category, { nullable: false })
  @JoinColumn({ name: 'category_id' })
  category!: Category;

  @Column({ type: 'varchar', length: 1000 })
  image!: string;

  @Column({
    name: 'rating_rate',
    type: 'numeric',
    precision: 3,
    scale: 1,
    transformer: numericTransformer,
  })
  ratingRate!: number;

  @Column({ name: 'rating_count', type: 'integer' })
  ratingCount!: number;
}
