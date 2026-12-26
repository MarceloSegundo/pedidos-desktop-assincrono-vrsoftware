package br.com.pedidos.desktop.polling;

import br.com.pedidos.desktop.api.ApiException;
import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.model.SituacaoPedido;
import br.com.pedidos.desktop.model.TextosStatus;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import javax.swing.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Consulta periodicamente o status dos pedidos pendentes.
 *
 * <p>O {@link Timer} dispara na EDT, as requisições rodam em um {@link CicloWorker} e os resultados
 * voltam para a EDT pelo {@code edt}. Os campos desta classe são acessados somente na EDT.
 */
public class StatusPoller {

    private static final Logger log = LoggerFactory.getLogger(StatusPoller.class);
    private static final int INTERVALO_MS = 3000;

    private final PedidoApiClient api;
    private final StatusListener listener;
    private final Executor edt;
    private final Timer timer;
    private final Set<UUID> pendentes = new LinkedHashSet<>();
    private boolean cicloEmAndamento;

    public StatusPoller(PedidoApiClient api, StatusListener listener, Executor edt) {
        this(api, listener, edt, INTERVALO_MS);
    }

    StatusPoller(PedidoApiClient api, StatusListener listener, Executor edt, int intervaloMs) {
        this.api = api;
        this.listener = listener;
        this.edt = edt;
        this.timer = new Timer(intervaloMs, evento -> consultarPendentes());
    }

    public void iniciar() {
        timer.start();
    }

    public void parar() {
        timer.stop();
    }

    public void acompanhar(UUID id) {
        pendentes.add(id);
    }

    Set<UUID> pendentes() {
        return pendentes;
    }

    private void consultarPendentes() {
        if (cicloEmAndamento || pendentes.isEmpty()) {
            return;
        }
        cicloEmAndamento = true;
        new CicloWorker(this, new ArrayList<>(pendentes)).execute();
    }

    void cicloEncerrado() {
        cicloEmAndamento = false;
    }

    /** Bloqueia durante as requisições; deve rodar fora da EDT. */
    void executarCiclo(List<UUID> ids) {
        String erroDoServidor = null;
        for (UUID id : ids) {
            try {
                tratarSituacao(id, api.consultarStatus(id));
            } catch (ApiException e) {
                if (e.getTipo() == ApiException.Tipo.SERVIDOR_OFFLINE) {
                    edt.execute(() -> listener.servidorIndisponivel(e.getMessage()));
                    return;
                }
                if (e.getTipo() == ApiException.Tipo.ERRO_SERVIDOR) {
                    erroDoServidor = e.getMessage();
                }
                tratarErro(id, e);
            }
        }
        avisarSituacaoDoServidor(erroDoServidor);
    }

    private void avisarSituacaoDoServidor(String erro) {
        if (erro == null) {
            edt.execute(listener::servidorDisponivel);
        } else {
            edt.execute(() -> listener.servidorIndisponivel(erro));
        }
    }

    private void tratarSituacao(UUID id, SituacaoPedido situacao) {
        switch (situacao) {
            case SUCESSO:
            case FALHA:
                encerrar(id, situacao.name());
                break;
            case PROCESSANDO:
                edt.execute(() -> listener.statusAtualizado(id, situacao.name()));
                break;
            default:
                break;
        }
    }

    /**
     * O pedido não encontrado continua pendente: se o backend reiniciou, o status em memória se perdeu,
     * mas o pedido pode estar na fila e ainda ser processado.
     */
    private void tratarErro(UUID id, ApiException erro) {
        if (erro.getTipo() == ApiException.Tipo.NAO_ENCONTRADO) {
            edt.execute(() -> listener.statusAtualizado(id, TextosStatus.NAO_ENCONTRADO));
        } else {
            log.warn("Pedido {}: status nao consultado: {}", id, erro.getMessage());
        }
    }

    private void encerrar(UUID id, String status) {
        log.info("Pedido {}: {}", id, status);
        edt.execute(() -> {
            pendentes.remove(id);
            listener.statusAtualizado(id, status);
        });
    }
}
