package br.com.pedidos.backend.web;

import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.service.PedidoService;
import java.util.UUID;
import javax.validation.Valid;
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

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PedidoAceitoResponse receber(@Valid @RequestBody PedidoRequest request) {
        Pedido pedido = request.paraPedido();
        service.receber(pedido);
        return new PedidoAceitoResponse(pedido.getId());
    }

    @GetMapping("/status/{id}")
    public StatusResponse consultarStatus(@PathVariable UUID id) {
        return new StatusResponse(id, service.consultar(id));
    }
}
