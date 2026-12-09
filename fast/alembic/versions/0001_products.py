from decimal import Decimal

import sqlalchemy as sa
from alembic import op

from fast.catalogue import CATEGORIES, PRODUCTS

revision = "0001_products"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    schema = "fastapi" if op.get_bind().dialect.name == "postgresql" else None
    category_reference = (
        "fastapi.categories.id" if schema is not None else "categories.id"
    )

    op.create_table(
        "categories",
        sa.Column("id", sa.BigInteger(), sa.Identity(), primary_key=True),
        sa.Column("name", sa.String(length=100), nullable=False, unique=True),
        schema=schema,
    )
    op.create_table(
        "products",
        sa.Column("id", sa.BigInteger(), sa.Identity(), primary_key=True),
        sa.Column("title", sa.String(length=255), nullable=False),
        sa.Column("price", sa.Numeric(12, 2), nullable=False),
        sa.Column("description", sa.Text()),
        sa.Column("category_id", sa.BigInteger(), nullable=False),
        sa.Column("image", sa.String(length=255)),
        sa.Column("rating_rate", sa.Numeric(3, 2)),
        sa.Column("rating_count", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(
            ["category_id"],
            [category_reference],
            ondelete="RESTRICT",
        ),
        schema=schema,
    )

    category_table = sa.table(
        "categories",
        sa.column("id", sa.BigInteger()),
        sa.column("name", sa.String(length=100)),
        schema=schema,
    )
    product_table = sa.table(
        "products",
        sa.column("id", sa.BigInteger()),
        sa.column("title", sa.String(length=255)),
        sa.column("price", sa.Numeric(12, 2)),
        sa.column("description", sa.Text()),
        sa.column("image", sa.String(length=255)),
        sa.column("rating_rate", sa.Numeric(3, 2)),
        sa.column("rating_count", sa.Integer()),
        sa.column("category_id", sa.BigInteger()),
        schema=schema,
    )
    op.bulk_insert(category_table, CATEGORIES)
    op.bulk_insert(
        product_table,
        [
            {
                **product,
                "price": Decimal(str(product["price"])),
                "rating_rate": Decimal(str(product["rating_rate"])),
            }
            for product in PRODUCTS
        ],
    )

    if op.get_bind().dialect.name == "postgresql":
        op.execute("ALTER TABLE fastapi.categories ALTER COLUMN id RESTART WITH 5")
        op.execute("ALTER TABLE fastapi.products ALTER COLUMN id RESTART WITH 21")


def downgrade() -> None:
    op.drop_table("products", schema="fastapi")
    op.drop_table("categories", schema="fastapi")
