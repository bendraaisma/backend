from pydantic import BaseModel, ConfigDict, Field


class Rating(BaseModel):
    model_config = ConfigDict(json_schema_extra={"additionalProperties": False})

    rate: float | None
    count: int = Field(json_schema_extra={"format": "int32"})


class Product(BaseModel):
    model_config = ConfigDict(
        from_attributes=True, json_schema_extra={"additionalProperties": False}
    )

    id: int = Field(json_schema_extra={"format": "int64"})
    title: str
    price: float
    description: str | None
    category: str
    image: str | None
    rating: Rating
