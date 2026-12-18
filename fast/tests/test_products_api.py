from decimal import Decimal
import os
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from unittest.mock import patch

from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from fast import main as run_server
from fast.catalogue import CATEGORIES, PRODUCTS
from fast.database import Base, get_session
from fast.main import app
from fast.models import Category, Product


class ServerEntryPointTests(TestCase):
    def test_binds_to_loopback_and_respects_port(self):
        with patch.dict(os.environ, {"PORT": "8123"}), patch("uvicorn.run") as run:
            run_server()

        run.assert_called_once_with("fast.main:app", host="127.0.0.1", port=8123)


class ProductApiIntegrationTests(TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.temporary_directory = TemporaryDirectory()
        database_path = Path(cls.temporary_directory.name) / "fastapi.db"
        cls.engine = create_engine(
            f"sqlite:///{database_path}",
            connect_args={"check_same_thread": False},
            execution_options={"schema_translate_map": {"fastapi": None}},
        )
        Base.metadata.create_all(cls.engine)
        cls.session_factory = sessionmaker(bind=cls.engine, expire_on_commit=False)

        with cls.session_factory() as session:
            session.add_all(Category(**category) for category in CATEGORIES)
            session.add_all(
                Product(
                    **{
                        **product,
                        "price": Decimal(str(product["price"])),
                        "rating_rate": Decimal(str(product["rating_rate"])),
                    }
                )
                for product in PRODUCTS
            )
            session.commit()

        def override_get_session():
            with cls.session_factory() as session:
                yield session

        app.dependency_overrides[get_session] = override_get_session
        cls.client = TestClient(app)

    @classmethod
    def tearDownClass(cls) -> None:
        cls.client.close()
        app.dependency_overrides.clear()
        cls.engine.dispose()
        cls.temporary_directory.cleanup()

    def test_get_products_returns_seeded_catalogue_in_java_api_format(self):
        response = self.client.get("/api/products")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.headers["content-type"], "application/json")
        products = response.json()
        self.assertEqual(len(products), 20)
        self.assertEqual([product["id"] for product in products], list(range(1, 21)))
        self.assertEqual(
            products[0],
            {
                "id": 1,
                "title": "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops",
                "price": 109.95,
                "description": (
                    "Your perfect pack for everyday use and walks in the forest. "
                    "Stash your laptop (up to 15 inches) in the padded sleeve, your everyday"
                ),
                "category": "men's clothing",
                "image": "81fPKd-2AYL._AC_SL1500_t.png",
                "rating": {"rate": 3.9, "count": 120},
            },
        )

    def test_products_endpoint_does_not_allow_writes(self):
        response = self.client.post("/api/products", json={})

        self.assertEqual(response.status_code, 405)

    def test_openapi_and_swagger_ui_document_the_catalogue(self):
        redirect = self.client.get("/", follow_redirects=False)
        self.assertEqual(redirect.status_code, 302)
        self.assertEqual(redirect.headers["location"], "/docs")
        response = self.client.get("/openapi.json")

        self.assertEqual(response.status_code, 200)
        document = response.json()
        self.assertEqual(document["info"]["title"], "Showcase Product Catalogue API")
        self.assertEqual(document["info"]["version"], "1.2.0")
        operation = document["paths"]["/api/products"]["get"]
        self.assertEqual(operation["operationId"], "listProducts")
        self.assertEqual(operation["tags"], ["Products"])
        self.assertEqual(set(document["components"]["schemas"]), {"Product", "Rating"})
        content = operation["responses"]["200"]["content"]["application/json"]
        self.assertEqual(content["example"][0]["rating"], {"rate": 4.5, "count": 10})
        self.assertEqual(self.client.get("/docs").status_code, 200)
