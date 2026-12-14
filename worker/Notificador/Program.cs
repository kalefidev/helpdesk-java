using Notificador;
using Npgsql;

var builder = Host.CreateApplicationBuilder(args);
builder.Logging.ClearProviders().AddJsonConsole();

var banco = builder.Configuration.GetConnectionString("Notificacoes")
    ?? "Host=localhost;Database=helpdesk;Username=helpdesk;Password=helpdesk";
builder.Services.AddSingleton(NpgsqlDataSource.Create(banco));
builder.Services.AddSingleton<RepositorioNotificacoes>();
builder.Services.AddSingleton<IRepositorioNotificacoes>(sp => sp.GetRequiredService<RepositorioNotificacoes>());
builder.Services.AddSingleton<Tratador>();
builder.Services.AddHostedService<Consumidor>();

builder.Build().Run();
