import { Column, Entity, PrimaryColumn } from 'typeorm';

const schema = process.env.NODE_ENV === 'test' ? undefined : 'nestjs';

@Entity({ name: 'categories', schema })
export class Category {
  @PrimaryColumn({ type: 'integer' })
  id!: number;

  @Column({ type: 'varchar', length: 100, unique: true })
  name!: string;
}
