from fastapi import Depends, FastAPI
from fastapi.responses import RedirectResponse
from sqlalchemy import select
from sqlalchemy.orm import Session, joinedload

from fast.database import get_session
from fast.models import Product as ProductModel
from fast.schemas import Product, Rating

app = FastAPI(
    title="Showcase Product Catalogue API",
    version="1.2.0",
    servers=[{"url": "/"}],
    description=(
        "The common, unauthenticated, read-only catalogue API. "
        "Search and category filtering are performed by clients."
    ),
)


@app.get("/", include_in_schema=False)
def documentation_redirect() -> RedirectResponse:
    return RedirectResponse("/docs", status_code=302)


@app.get(
    "/api/products",
    response_model=list[Product],
    tags=["Products"],
    operation_id="listProducts",
    summary="List products",
    description="Returns the complete catalogue in ascending product ID order.",
    responses={
        200: {
            "description": "The catalogue, which may be empty.",
            "content": {
                "application/json": {
                    "example": [
                        {
                            "id": 1,
                            "title": "Example product",
                            "price": 19.95,
                            "description": "An example catalogue item.",
                            "category": "accessories",
                            "image": "example.png",
                            "rating": {"rate": 4.5, "count": 10},
                        }
                    ]
                }
            },
        },
        "default": {"description": "An unexpected server error. Error bodies vary by backend."}
    },
)
def list_products(session: Session = Depends(get_session)) -> list[Product]:
    products = session.scalars(
        select(ProductModel)
        .options(joinedload(ProductModel.category))
        .order_by(ProductModel.id)
    ).all()
    return [
        Product(
            id=product.id,
            title=product.title,
            price=float(product.price),
            description=product.description,
            category=product.category.name,
            image=product.image,
            rating=Rating(
                rate=(
                    float(product.rating_rate)
                    if product.rating_rate is not None
                    else None
                ),
                count=product.rating_count,
            ),
        )
        for product in products
    ]
