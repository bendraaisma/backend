from pydantic import BaseModel, ConfigDict


class ProductRating(BaseModel):
    rate: float | None
    count: int


class ProductResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    price: float
    description: str | None
    category: str
    image: str | None
    rating: ProductRating
