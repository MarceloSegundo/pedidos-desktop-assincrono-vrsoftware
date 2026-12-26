package br.com.pedidos.desktop.polling;

import java.util.UUID;

/** Recebe, na EDT, os resultados das consultas de status. */
public interface StatusListener {

    void statusAtualizado(UUID id, String status);

    void servidorIndisponivel(String mensagem);

    void servidorDisponivel();
}
