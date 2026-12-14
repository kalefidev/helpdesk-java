using Npgsql;

namespace Notificador;

/// <summary>Schema próprio: não interfere no Flyway da API, que usa o "public" do mesmo Postgres.</summary>
public class RepositorioNotificacoes(NpgsqlDataSource db) : IRepositorioNotificacoes
{
    public async Task CriarTabelaAsync(CancellationToken ct)
    {
        await using var cmd = db.CreateCommand("""
            CREATE SCHEMA IF NOT EXISTS notificador;
            CREATE TABLE IF NOT EXISTS notificador.notificacoes (
                id           bigserial PRIMARY KEY,
                id_evento    uuid NOT NULL UNIQUE,
                tipo         text NOT NULL,
                chamado_id   bigint NOT NULL,
                destinatario text NOT NULL,
                mensagem     text NOT NULL,
                criada_em    timestamptz NOT NULL DEFAULT now())
            """);
        await cmd.ExecuteNonQueryAsync(ct);
    }

    public async Task<bool> RegistrarAsync(Evento e, string mensagem, CancellationToken ct)
    {
        await using var cmd = db.CreateCommand("""
            INSERT INTO notificador.notificacoes (id_evento, tipo, chamado_id, destinatario, mensagem)
            VALUES ($1, $2, $3, $4, $5) ON CONFLICT (id_evento) DO NOTHING
            """);
        cmd.Parameters.Add(new() { Value = e.IdEvento });
        cmd.Parameters.Add(new() { Value = e.Tipo });
        cmd.Parameters.Add(new() { Value = e.ChamadoId });
        cmd.Parameters.Add(new() { Value = e.Solicitante });
        cmd.Parameters.Add(new() { Value = mensagem });
        return await cmd.ExecuteNonQueryAsync(ct) == 1;
    }
}
