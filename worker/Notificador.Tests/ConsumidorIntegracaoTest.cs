using System.Text;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.Logging.Abstractions;
using Npgsql;
using RabbitMQ.Client;
using Testcontainers.PostgreSql;
using Testcontainers.RabbitMq;

namespace Notificador.Tests;

public class ConsumidorIntegracaoTest : IAsyncLifetime
{
    readonly RabbitMqContainer rabbit = new RabbitMqBuilder("rabbitmq:4-management-alpine").Build();
    readonly PostgreSqlContainer postgres = new PostgreSqlBuilder("postgres:17-alpine").Build();

    public Task InitializeAsync() => Task.WhenAll(rabbit.StartAsync(), postgres.StartAsync());
    public async Task DisposeAsync()
    {
        await rabbit.DisposeAsync();
        await postgres.DisposeAsync();
    }

    [Fact]
    public async Task GravaUmaNotificacaoPorEventoEMandaMensagemIlegivelParaDlq()
    {
        await using var db = NpgsqlDataSource.Create(postgres.GetConnectionString());
        var repo = new RepositorioNotificacoes(db);
        var config = new ConfigurationBuilder()
            .AddInMemoryCollection(new Dictionary<string, string?> { ["Rabbit:Uri"] = rabbit.GetConnectionString() })
            .Build();
        var consumidor = new Consumidor(config, new Tratador(repo, NullLogger<Tratador>.Instance), repo, NullLogger<Consumidor>.Instance);
        await consumidor.StartAsync(default);
        await consumidor.Pronto.Task.WaitAsync(TimeSpan.FromSeconds(30));

        var fabrica = new ConnectionFactory { Uri = new Uri(rabbit.GetConnectionString()) };
        await using var conexao = await fabrica.CreateConnectionAsync();
        await using var canal = await conexao.CreateChannelAsync();
        var evento = Encoding.UTF8.GetBytes(
            $$"""{"idEvento":"{{Guid.NewGuid()}}","tipo":"chamado.criado","chamadoId":1,"titulo":"VPN","prioridade":"ALTA","status":"ABERTO","solicitante":"ana"}""");
        await canal.BasicPublishAsync(Consumidor.Exchange, "chamado.criado", evento);
        await canal.BasicPublishAsync(Consumidor.Exchange, "chamado.criado", evento);
        await canal.BasicPublishAsync(Consumidor.Exchange, "chamado.criado", Encoding.UTF8.GetBytes("lixo"));

        long notificacoes = 0;
        uint naDlq = 0;
        for (var i = 0; i < 50 && (notificacoes < 1 || naDlq < 1); i++)
        {
            await Task.Delay(200);
            await using var cmd = db.CreateCommand("SELECT count(*) FROM notificador.notificacoes");
            notificacoes = (long)(await cmd.ExecuteScalarAsync())!;
            naDlq = (await canal.QueueDeclarePassiveAsync(Consumidor.Dlq)).MessageCount;
        }
        await Task.Delay(500);
        await using var final = db.CreateCommand("SELECT count(*) FROM notificador.notificacoes");

        Assert.Equal(1L, (long)(await final.ExecuteScalarAsync())!);
        Assert.Equal(1u, naDlq);
        await consumidor.StopAsync(default);
    }
}
