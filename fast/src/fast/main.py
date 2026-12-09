from fastapi import Depends, FastAPI
from sqlalchemy import select
from sqlalchemy.orm import Session, joinedload

from fast.database import get_session
from fast.models import Product
from fast.schemas import ProductRating, ProductResponse

app = FastAPI(title="Showcase FastAPI Products API")


@app.get("/api/products", response_model=list[ProductResponse])
def list_products(session: Session = Depends(get_session)) -> list[ProductResponse]:
    products = session.scalars(
        select(Product)
        .options(joinedload(Product.category))
        .order_by(Product.id)
    ).all()
    return [
        ProductResponse(
            id=product.id,
            title=product.title,
            price=float(product.price),
            description=product.description,
            category=product.category.name,
            image=product.image,
            rating=ProductRating(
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
