FROM mcr.microsoft.com/dotnet/sdk:11.0 AS build

WORKDIR /src
COPY aspnet/AspNetBackend.csproj ./
RUN dotnet restore
COPY aspnet/ ./
RUN dotnet publish AspNetBackend.csproj \
    --configuration Release \
    --no-restore \
    --output /app/publish

FROM mcr.microsoft.com/dotnet/aspnet:11.0

WORKDIR /app
COPY --from=build /app/publish ./

ENV ASPNETCORE_URLS=http://+:8080
EXPOSE 8080

USER $APP_UID

ENTRYPOINT ["dotnet", "AspNetBackend.dll"]
