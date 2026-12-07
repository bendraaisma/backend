from decimal import Decimal
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase

from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from fast.catalogue import CATEGORIES, PRODUCTS
from fast.database import Base, get_session
from fast.main import app
from fast.models import Category, Product


class ProductApiIntegrationTests(TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.temporary_directory = TemporaryDirectory()
        database_path = Path(cls.temporary_directory.name) / "products.sqlite3"
        cls.engine = create_engine(
            f"sqlite:///{database_path}",
            connect_args={"check_same_thread": False},
            execution_options={"schema_translate_map": {"fast": None}},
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
                "image": (
                    "http://showcase-images.web.garage.localhost:3902/"
                    "81fPKd-2AYL._AC_SL1500_t.png"
                ),
                "rating": {"rate": 3.9, "count": 120},
            },
        )

    def test_products_endpoint_does_not_allow_writes(self):
        response = self.client.post("/api/products", json={})

        self.assertEqual(response.status_code, 405)
