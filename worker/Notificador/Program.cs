using Notificador;
using Npgsql;
using Prometheus;

var builder = Host.CreateApplicationBuilder(args);
builder.Logging.ClearProviders().AddJsonConsole();

var banco = builder.Configuration.GetConnectionString("Notificacoes")
    ?? "Host=localhost;Database=helpdesk;Username=helpdesk;Password=helpdesk";
builder.Services.AddSingleton(NpgsqlDataSource.Create(banco));
builder.Services.AddSingleton<RepositorioNotificacoes>();
builder.Services.AddSingleton<IRepositorioNotificacoes>(sp => sp.GetRequiredService<RepositorioNotificacoes>());
builder.Services.AddSingleton<Tratador>();
builder.Services.AddHostedService<Consumidor>();

// /metrics para o Prometheus (no Windows o HttpListener pode exigir netsh urlacl).
using var metricas = new MetricServer(port: builder.Configuration.GetValue("Metricas:Porta", 9091)).Start();
builder.Build().Run();
