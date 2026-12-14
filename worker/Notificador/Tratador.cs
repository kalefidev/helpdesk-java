using System.Text.Json;
using Prometheus;

namespace Notificador;

public record Evento(Guid IdEvento, string Tipo, long ChamadoId, string Titulo, string Prioridade, string Status, string Solicitante,
    DateTimeOffset? OcorridoEm = null);

public enum Resultado { Processado, Duplicado, Retentar, Descartar }

public interface IRepositorioNotificacoes
{
    /// <returns>false quando o idEvento já foi registrado (entrega repetida).</returns>
    Task<bool> RegistrarAsync(Evento evento, string mensagem, CancellationToken ct);
}

/// <summary>Decide o destino de cada mensagem; não conhece o RabbitMQ.</summary>
public class Tratador(IRepositorioNotificacoes repositorio, ILogger<Tratador> log)
{
    public const int MaxTentativas = 3;

    static readonly Counter Eventos = Metrics.CreateCounter(
        "notificador_eventos_total", "Mensagens tratadas pelo worker, por resultado", "resultado");
    static readonly Histogram TempoNaFila = Metrics.CreateHistogram(
        "notificador_tempo_ate_notificar_segundos", "Tempo entre o evento na API e a notificacao registrada");

    public async Task<Resultado> TratarAsync(ReadOnlyMemory<byte> corpo, int tentativasAnteriores, CancellationToken ct)
    {
        var resultado = await TratarSemMetricaAsync(corpo, tentativasAnteriores, ct);
        Eventos.WithLabels(resultado.ToString().ToLowerInvariant()).Inc();
        return resultado;
    }

    async Task<Resultado> TratarSemMetricaAsync(ReadOnlyMemory<byte> corpo, int tentativasAnteriores, CancellationToken ct)
    {
        Evento? evento;
        try
        {
            evento = JsonSerializer.Deserialize<Evento>(corpo.Span, JsonSerializerOptions.Web);
        }
        catch (JsonException ex)
        {
            log.LogError(ex, "Mensagem ilegivel enviada para a DLQ");
            return Resultado.Descartar;
        }
        if (evento is null || evento.IdEvento == Guid.Empty)
        {
            log.LogError("Mensagem sem idEvento enviada para a DLQ");
            return Resultado.Descartar;
        }

        try
        {
            if (!await repositorio.RegistrarAsync(evento, Mensagem(evento), ct))
            {
                log.LogInformation("Evento {IdEvento} repetido, ignorado", evento.IdEvento);
                return Resultado.Duplicado;
            }
            if (evento.OcorridoEm is { } quando)
                TempoNaFila.Observe((DateTimeOffset.UtcNow - quando).TotalSeconds);
            log.LogInformation("E-mail simulado para {Destinatario}: chamado {ChamadoId} {Tipo} ({Status})",
                evento.Solicitante, evento.ChamadoId, evento.Tipo, evento.Status);
            return Resultado.Processado;
        }
        catch (Exception ex) when (ex is not OperationCanceledException)
        {
            var tentativa = tentativasAnteriores + 1;
            log.LogWarning(ex, "Falha no evento {IdEvento}, tentativa {Tentativa} de {Max}", evento.IdEvento, tentativa, MaxTentativas);
            return tentativa >= MaxTentativas ? Resultado.Descartar : Resultado.Retentar;
        }
    }

    public static string Mensagem(Evento e) => e.Tipo == "chamado.criado"
        ? $"Seu chamado #{e.ChamadoId} \"{e.Titulo}\" foi aberto com prioridade {e.Prioridade}."
        : $"Seu chamado #{e.ChamadoId} \"{e.Titulo}\" agora está {e.Status}.";
}
