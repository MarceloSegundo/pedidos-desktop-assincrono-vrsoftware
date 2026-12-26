package br.com.pedidos.backend.web;

import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.service.PedidoService;
import java.util.UUID;
import javax.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private static final Logger log = LoggerFactory.getLogger(PedidoController.class);

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PedidoAceitoResponse receber(@Valid @RequestBody PedidoRequest request) {
        Pedido pedido = request.paraPedido();
        log.info("POST /api/pedidos: id={}, produto={}, quantidade={}, dataCriacao={}",
                pedido.getId(), semQuebraDeLinha(pedido.getProduto()),
                pedido.getQuantidade(), pedido.getDataCriacao());
        service.receber(pedido);
        return new PedidoAceitoResponse(pedido.getId());
    }

    @GetMapping("/status/{id}")
    public StatusResponse consultarStatus(@PathVariable UUID id) {
        SituacaoPedido situacao = service.consultar(id);
        log.info("GET /api/pedidos/status/{}: {}", id, situacao);
        return new StatusResponse(id, situacao);
    }

    /** Impede que o texto enviado pelo cliente crie linhas falsas no log. */
    private static String semQuebraDeLinha(String texto) {
        return texto.replaceAll("[\\r\\n]", "_");
    }
}
