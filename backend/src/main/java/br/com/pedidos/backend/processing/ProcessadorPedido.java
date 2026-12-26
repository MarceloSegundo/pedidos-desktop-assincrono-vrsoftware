package br.com.pedidos.backend.processing;

import br.com.pedidos.backend.exception.ExcecaoDeProcessamento;
import br.com.pedidos.backend.model.Pedido;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import org.springframework.stereotype.Component;

/** Simula o processamento: demora de 1 a 3 segundos e falha em 20% dos casos. */
@Component
public class ProcessadorPedido {

    private static final long DURACAO_MINIMA_MS = 1000;
    private static final long VARIACAO_MS = 2000;
    private static final double CHANCE_DE_FALHA = 0.2;

    private final DoubleSupplier aleatorio;
    private final Pausa pausa;

    public ProcessadorPedido() {
        this(() -> ThreadLocalRandom.current().nextDouble(), Thread::sleep);
    }

    /** Permite aos testes definir os valores sorteados, de 0 (inclusive) a 1 (exclusive), e não esperar. */
    ProcessadorPedido(DoubleSupplier aleatorio, Pausa pausa) {
        this.aleatorio = aleatorio;
        this.pausa = pausa;
    }

    public void processar(Pedido pedido) {
        aguardar(DURACAO_MINIMA_MS + (long) (aleatorio.getAsDouble() * VARIACAO_MS));
        if (aleatorio.getAsDouble() < CHANCE_DE_FALHA) {
            throw new ExcecaoDeProcessamento("Falha simulada no processamento do pedido " + pedido.getId());
        }
    }

    private void aguardar(long milissegundos) {
        try {
            pausa.aguardar(milissegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExcecaoDeProcessamento("Processamento interrompido", e);
        }
    }
}
