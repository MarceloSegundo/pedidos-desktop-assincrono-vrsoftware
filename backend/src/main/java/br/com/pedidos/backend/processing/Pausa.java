package br.com.pedidos.backend.processing;

/** Existe porque as interfaces funcionais do Java não aceitam a {@link InterruptedException} do sleep. */
@FunctionalInterface
public interface Pausa {

    void aguardar(long milissegundos) throws InterruptedException;
}
