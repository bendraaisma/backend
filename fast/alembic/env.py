from logging.config import fileConfig

from alembic import context
from sqlalchemy import text

from fast.database import engine
from fast.models import Base

config = context.config

if config.config_file_name is not None:
    fileConfig(config.config_file_name)

target_metadata = Base.metadata


def run_migrations_offline() -> None:
    url = str(engine.url)
    version_schema = "fastapi" if engine.dialect.name == "postgresql" else None
    context.configure(
        url=url,
        target_metadata=target_metadata,
        literal_binds=True,
        dialect_opts={"paramstyle": "named"},
        version_table_schema=version_schema,
    )

    with context.begin_transaction():
        context.run_migrations()


def run_migrations_online() -> None:
    with engine.connect() as connection:
        version_schema = None
        if connection.dialect.name == "postgresql":
            connection.execute(text("CREATE SCHEMA IF NOT EXISTS fastapi"))
            connection.commit()
            version_schema = "fastapi"

        context.configure(
            connection=connection,
            target_metadata=target_metadata,
            version_table_schema=version_schema,
        )

        with context.begin_transaction():
            context.run_migrations()


if context.is_offline_mode():
    run_migrations_offline()
else:
    run_migrations_online()
