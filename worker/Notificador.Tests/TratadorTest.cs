using System.Text;
using Microsoft.Extensions.Logging.Abstractions;

namespace Notificador.Tests;

public class TratadorTest
{
    class RepositorioFalso : IRepositorioNotificacoes
    {
        public readonly HashSet<Guid> Ids = [];
        public bool Falhar;

        public Task<bool> RegistrarAsync(Evento e, string mensagem, CancellationToken ct) =>
            Falhar ? throw new InvalidOperationException("banco fora") : Task.FromResult(Ids.Add(e.IdEvento));
    }

    readonly RepositorioFalso repo = new();
    Tratador Tratador() => new(repo, NullLogger<Tratador>.Instance);

    static ReadOnlyMemory<byte> Json(Guid id) => Encoding.UTF8.GetBytes(
        $$"""{"idEvento":"{{id}}","tipo":"chamado.criado","chamadoId":7,"titulo":"VPN","prioridade":"ALTA","status":"ABERTO","solicitante":"ana","ocorridoEm":"2026-12-14T10:00:00Z"}""");

    [Fact]
    public async Task RegistraEventoNovoEIgnoraRepetido()
    {
        var id = Guid.NewGuid();

        Assert.Equal(Resultado.Processado, await Tratador().TratarAsync(Json(id), 0, default));
        Assert.Equal(Resultado.Duplicado, await Tratador().TratarAsync(Json(id), 0, default));
        Assert.Single(repo.Ids);
    }

    [Theory]
    [InlineData("nao e json")]
    [InlineData("{\"tipo\":\"chamado.criado\"}")]
    public async Task MensagemIlegivelOuSemIdVaiDiretoParaDlq(string corpo)
    {
        Assert.Equal(Resultado.Descartar, await Tratador().TratarAsync(Encoding.UTF8.GetBytes(corpo), 0, default));
    }

    [Theory]
    [InlineData(0, Resultado.Retentar)]
    [InlineData(1, Resultado.Retentar)]
    [InlineData(2, Resultado.Descartar)]
    public async Task FalhaRetentaAteOLimiteEDepoisDescarta(int tentativasAnteriores, Resultado esperado)
    {
        repo.Falhar = true;

        Assert.Equal(esperado, await Tratador().TratarAsync(Json(Guid.NewGuid()), tentativasAnteriores, default));
    }

    [Fact]
    public void MontaMensagemPorTipo()
    {
        var e = new Evento(Guid.NewGuid(), "chamado.status_alterado", 7, "VPN", "ALTA", "RESOLVIDO", "ana");

        Assert.Equal("Seu chamado #7 \"VPN\" agora está RESOLVIDO.", Notificador.Tratador.Mensagem(e));
    }
}
