package br.com.pedidos.desktop;

import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.ui.PedidosFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import okhttp3.HttpUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DesktopApplication {

    private static final Logger log = LoggerFactory.getLogger(DesktopApplication.class);
    private static final String URL_PADRAO = "http://localhost:8080";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(DesktopApplication::iniciar);
    }

    private static void iniciar() {
        String endereco = System.getenv().getOrDefault("BACKEND_URL", URL_PADRAO);
        HttpUrl url = HttpUrl.parse(endereco);
        if (url == null) {
            log.error("BACKEND_URL invalida: {}", endereco);
            JOptionPane.showMessageDialog(null, "BACKEND_URL inválida: " + endereco,
                    "Configuração inválida", JOptionPane.ERROR_MESSAGE);
            return;
        }
        log.info("Usando o backend em {}", url);
        new PedidosFrame(new PedidoApiClient(url)).setVisible(true);
    }
}
