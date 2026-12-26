package br.com.pedidos.desktop.ui;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.pedidos.desktop.model.Pedido;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.event.TableModelEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PedidoTableModelTest {

    private final Pedido teclado = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());
    private final Pedido mouse = new Pedido(UUID.randomUUID(), "Mouse", 1, LocalDateTime.now());
    private final PedidoTableModel tabela = new PedidoTableModel();
    private final List<TableModelEvent> eventos = new ArrayList<>();

    @BeforeEach
    void preencher() {
        tabela.adicionar(teclado, "A");
        tabela.adicionar(mouse, "B");
        tabela.addTableModelListener(eventos::add);
    }

    @Test
    void exibeOsDadosDoPedido() {
        assertThat(tabela.getRowCount()).isEqualTo(2);
        assertThat(linha(-1)).containsExactly("ID", "Produto", "Quantidade", "Status");
        assertThat(linha(0)).containsExactly(teclado.getId(), "Teclado", 2, "A");
        assertThat(linha(1)).containsExactly(mouse.getId(), "Mouse", 1, "B");
    }

    @Test
    void atualizaSomenteALinhaDoPedido() {
        tabela.atualizarStatus(mouse.getId(), "SUCESSO");

        assertThat(linha(0)).endsWith("A");
        assertThat(linha(1)).endsWith("SUCESSO");
        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).getFirstRow()).isEqualTo(1);
        assertThat(eventos.get(0).getLastRow()).isEqualTo(1);
        assertThat(eventos.get(0).getType()).isEqualTo(TableModelEvent.UPDATE);
    }

    @Test
    void avisaATabelaQuandoAdicionaLinha() {
        tabela.adicionar(new Pedido(UUID.randomUUID(), "Monitor", 1, LocalDateTime.now()), "C");

        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).getType()).isEqualTo(TableModelEvent.INSERT);
        assertThat(eventos.get(0).getFirstRow()).isEqualTo(2);
    }

    @Test
    void ignoraPedidoDesconhecido() {
        tabela.atualizarStatus(UUID.randomUUID(), "SUCESSO");

        assertThat(eventos).isEmpty();
    }

    @Test
    void naoPermiteEdicao() {
        for (int coluna = 0; coluna < tabela.getColumnCount(); coluna++) {
            assertThat(tabela.isCellEditable(0, coluna)).isFalse();
        }
    }

    /** Linha -1 devolve o cabeçalho. */
    private List<Object> linha(int linha) {
        List<Object> valores = new ArrayList<>();
        for (int coluna = 0; coluna < tabela.getColumnCount(); coluna++) {
            valores.add(linha < 0 ? tabela.getColumnName(coluna) : tabela.getValueAt(linha, coluna));
        }
        return valores;
    }
}
