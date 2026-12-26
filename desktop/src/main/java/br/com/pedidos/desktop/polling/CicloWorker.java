package br.com.pedidos.desktop.polling;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Executa um ciclo de consultas fora da EDT. */
class CicloWorker extends SwingWorker<Void, Void> {

    private static final Logger log = LoggerFactory.getLogger(CicloWorker.class);

    private final StatusPoller poller;
    private final List<UUID> ids;

    CicloWorker(StatusPoller poller, List<UUID> ids) {
        this.poller = poller;
        this.ids = ids;
    }

    @Override
    protected Void doInBackground() {
        poller.executarCiclo(ids);
        return null;
    }

    /** Roda na EDT. O {@code get()} revela exceções que o SwingWorker esconderia. */
    @Override
    protected void done() {
        poller.cicloEncerrado();
        try {
            get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            log.error("Erro inesperado ao consultar status", e.getCause());
        }
    }
}
