import { ApiProperty, ApiSchema } from '@nestjs/swagger';

@ApiSchema({ additionalProperties: false })
export class Rating {
  @ApiProperty({ anyOf: [{ type: 'number' }, { type: 'null' }] })
  rate!: number | null;

  @ApiProperty({ type: 'integer', format: 'int32' })
  count!: number;
}

@ApiSchema({ additionalProperties: false })
export class Product {
  @ApiProperty({ type: 'integer', format: 'int64' })
  id!: number;

  @ApiProperty()
  title!: string;

  @ApiProperty()
  price!: number;

  @ApiProperty({ anyOf: [{ type: 'string' }, { type: 'null' }] })
  description!: string | null;

  @ApiProperty()
  category!: string;

  @ApiProperty({ anyOf: [{ type: 'string' }, { type: 'null' }] })
  image!: string | null;

  @ApiProperty({ type: Rating })
  rating!: Rating;
}
