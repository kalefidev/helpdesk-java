using RabbitMQ.Client;
using RabbitMQ.Client.Events;

namespace Notificador;

/// <summary>
/// Consome "notificacoes" com ack manual. Falha volta pela fila de espera (TTL) até
/// <see cref="Tratador.MaxTentativas"/>; depois, ou se a mensagem for ilegível, vai para a DLQ.
/// </summary>
public class Consumidor(IConfiguration config, Tratador tratador, RepositorioNotificacoes repositorio, ILogger<Consumidor> log)
    : BackgroundService
{
    public const string Exchange = "helpdesk", Fila = "notificacoes", Espera = "notificacoes.espera", Dlq = "notificacoes.dlq";
    const string HeaderTentativas = "x-tentativas";

    IConnection? conexao;
    public TaskCompletionSource Pronto { get; } = new(TaskCreationOptions.RunContinuationsAsynchronously);

    protected override async Task ExecuteAsync(CancellationToken ct)
    {
        await repositorio.CriarTabelaAsync(ct);
        var fabrica = new ConnectionFactory { Uri = new Uri(config["Rabbit:Uri"] ?? "amqp://guest:guest@localhost:5672") };
        conexao = await fabrica.CreateConnectionAsync(ct);
        var canal = await conexao.CreateChannelAsync(cancellationToken: ct);

        await canal.ExchangeDeclareAsync(Exchange, ExchangeType.Topic, durable: true, cancellationToken: ct);
        await canal.QueueDeclareAsync(Fila, durable: true, exclusive: false, autoDelete: false, cancellationToken: ct);
        await canal.QueueBindAsync(Fila, Exchange, "chamado.#", cancellationToken: ct);
        await canal.QueueDeclareAsync(Espera, durable: true, exclusive: false, autoDelete: false, arguments: new Dictionary<string, object?>
        {
            ["x-message-ttl"] = 5000,
            ["x-dead-letter-exchange"] = "",
            ["x-dead-letter-routing-key"] = Fila,
        }, cancellationToken: ct);
        await canal.QueueDeclareAsync(Dlq, durable: true, exclusive: false, autoDelete: false, cancellationToken: ct);

        await canal.BasicQosAsync(0, 10, false, ct);
        var consumidor = new AsyncEventingBasicConsumer(canal);
        consumidor.ReceivedAsync += (_, msg) => ReceberAsync(canal, msg, ct);
        await canal.BasicConsumeAsync(Fila, autoAck: false, consumidor, ct);
        log.LogInformation("Consumindo a fila {Fila}", Fila);
        Pronto.TrySetResult();
    }

    async Task ReceberAsync(IChannel canal, BasicDeliverEventArgs msg, CancellationToken ct)
    {
        var tentativas = msg.BasicProperties.Headers?.TryGetValue(HeaderTentativas, out var valor) == true ? Convert.ToInt32(valor) : 0;
        var resultado = await tratador.TratarAsync(msg.Body, tentativas, ct);

        if (resultado is Resultado.Retentar or Resultado.Descartar)
        {
            var props = new BasicProperties
            {
                Persistent = true,
                ContentType = msg.BasicProperties.ContentType,
                Headers = new Dictionary<string, object?> { [HeaderTentativas] = tentativas + 1 },
            };
            var destino = resultado == Resultado.Retentar ? Espera : Dlq;
            await canal.BasicPublishAsync("", destino, false, props, msg.Body, ct);
        }
        await canal.BasicAckAsync(msg.DeliveryTag, false, ct);
    }

    public override async Task StopAsync(CancellationToken ct)
    {
        await base.StopAsync(ct);
        if (conexao is not null) await conexao.CloseAsync(ct);
    }
}
