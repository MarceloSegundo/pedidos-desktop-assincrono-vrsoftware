package br.com.pedidos.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConstructorBinding;

/** Nomes das filas, todos terminados com o sufixo configurado em {@code pedidos.filas.sufixo}. */
@ConfigurationProperties("pedidos.filas")
@ConstructorBinding
public class FilasProperties {

    private final String sufixo;

    public FilasProperties(String sufixo) {
        this.sufixo = sufixo;
    }

    public String entrada() {
        return "pedidos.entrada." + sufixo;
    }

    public String dlq() {
        return entrada() + ".dlq";
    }

    public String statusSucesso() {
        return "pedidos.status.sucesso." + sufixo;
    }

    public String statusFalha() {
        return "pedidos.status.falha." + sufixo;
    }
}
