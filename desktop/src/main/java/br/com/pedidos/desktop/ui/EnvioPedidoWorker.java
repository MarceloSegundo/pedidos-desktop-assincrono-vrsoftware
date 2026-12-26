package br.com.pedidos.desktop.ui;

import br.com.pedidos.desktop.api.ApiException;
import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.model.Pedido;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Envia um pedido fora da EDT e avisa o resultado na EDT. */
class EnvioPedidoWorker extends SwingWorker<Void, Void> {

    private static final Logger log = LoggerFactory.getLogger(EnvioPedidoWorker.class);

    private final PedidoApiClient api;
    private final Pedido pedido;
    private final Runnable aoAceitar;
    private final Consumer<String> aoFalhar;

    EnvioPedidoWorker(PedidoApiClient api, Pedido pedido, Runnable aoAceitar, Consumer<String> aoFalhar) {
        this.api = api;
        this.pedido = pedido;
        this.aoAceitar = aoAceitar;
        this.aoFalhar = aoFalhar;
    }

    @Override
    protected Void doInBackground() throws ApiException {
        api.enviar(pedido);
        return null;
    }

    @Override
    protected void done() {
        try {
            get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        } catch (ExecutionException e) {
            aoFalhar.accept(mensagemPara(e.getCause()));
            return;
        }
        log.info("Pedido {} enviado", pedido.getId());
        aoAceitar.run();
    }

    private String mensagemPara(Throwable causa) {
        if (causa instanceof ApiException) {
            log.warn("Pedido {} nao enviado: {}", pedido.getId(), causa.getMessage());
            return causa.getMessage();
        }
        log.error("Pedido {}: erro inesperado no envio", pedido.getId(), causa);
        return "Erro inesperado ao enviar o pedido.";
    }
}
