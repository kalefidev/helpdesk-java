FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY Notificador/Notificador.csproj Notificador/
RUN dotnet restore Notificador/Notificador.csproj
COPY Notificador/ Notificador/
RUN dotnet publish Notificador/Notificador.csproj -c Release -o /out --no-restore

FROM mcr.microsoft.com/dotnet/runtime:10.0
WORKDIR /app
COPY --from=build /out .
# Usuário app (UID 1654) que a imagem oficial do .NET já traz.
USER $APP_UID
EXPOSE 9091
ENTRYPOINT ["dotnet", "Notificador.dll"]
