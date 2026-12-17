import os


def main() -> None:
    import uvicorn

    uvicorn.run(
        "fast.main:app",
        host="127.0.0.1",
        port=int(os.environ.get("PORT", "8000")),
    )
