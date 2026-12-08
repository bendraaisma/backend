import type { MigrationInterface, QueryRunner } from 'typeorm';
import { CATEGORIES, PRODUCTS } from '../../products/catalogue.js';

export class InitialProducts1796604600000 implements MigrationInterface {
  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('CREATE SCHEMA IF NOT EXISTS "nestjs"');
    await queryRunner.query(`
      CREATE TABLE "nestjs"."categories" (
        "id" INTEGER PRIMARY KEY,
        "name" VARCHAR(100) NOT NULL UNIQUE
      )
    `);
    await queryRunner.query(`
      CREATE TABLE "nestjs"."products" (
        "id" INTEGER PRIMARY KEY,
        "title" VARCHAR(255) NOT NULL,
        "price" NUMERIC(12, 2) NOT NULL,
        "description" TEXT NOT NULL,
        "category_id" INTEGER NOT NULL REFERENCES "nestjs"."categories" ("id"),
        "image" VARCHAR(1000) NOT NULL,
        "rating_rate" NUMERIC(3, 1) NOT NULL,
        "rating_count" INTEGER NOT NULL
      )
    `);

    for (const category of CATEGORIES) {
      await queryRunner.query(
        'INSERT INTO "nestjs"."categories" ("id", "name") VALUES ($1, $2)',
        [category.id, category.name],
      );
    }

    for (const product of PRODUCTS) {
      await queryRunner.query(
        `INSERT INTO "nestjs"."products"
          ("id", "title", "price", "description", "category_id", "image",
           "rating_rate", "rating_count")
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8)`,
        [
          product.id,
          product.title,
          product.price,
          product.description,
          product.categoryId,
          product.image,
          product.ratingRate,
          product.ratingCount,
        ],
      );
    }
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('DROP SCHEMA IF EXISTS "nestjs" CASCADE');
  }
}
