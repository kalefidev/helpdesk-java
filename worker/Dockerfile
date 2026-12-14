FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY Notificador/Notificador.csproj Notificador/
RUN dotnet restore Notificador/Notificador.csproj
COPY Notificador/ Notificador/
RUN dotnet publish Notificador/Notificador.csproj -c Release -o /out --no-restore

FROM mcr.microsoft.com/dotnet/runtime:10.0
WORKDIR /app
COPY --from=build /out .
EXPOSE 9091
ENTRYPOINT ["dotnet", "Notificador.dll"]
