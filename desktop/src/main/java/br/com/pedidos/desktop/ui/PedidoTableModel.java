package br.com.pedidos.desktop.ui;

import br.com.pedidos.desktop.model.Pedido;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.swing.table.AbstractTableModel;

/** Pedidos exibidos na tabela. Deve ser usado somente na EDT. */
public class PedidoTableModel extends AbstractTableModel {

    private static final String[] COLUNAS = {"ID", "Produto", "Quantidade", "Status"};

    private final List<LinhaPedido> linhas = new ArrayList<>();
    private final Map<UUID, Integer> indicePorId = new HashMap<>();

    public void adicionar(Pedido pedido, String status) {
        int indice = linhas.size();
        linhas.add(new LinhaPedido(pedido, status));
        indicePorId.put(pedido.getId(), indice);
        fireTableRowsInserted(indice, indice);
    }

    public void atualizarStatus(UUID id, String status) {
        Integer indice = indicePorId.get(id);
        if (indice == null) {
            return;
        }
        linhas.get(indice).setStatus(status);
        fireTableRowsUpdated(indice, indice);
    }

    @Override
    public int getRowCount() {
        return linhas.size();
    }

    @Override
    public int getColumnCount() {
        return COLUNAS.length;
    }

    @Override
    public String getColumnName(int coluna) {
        return COLUNAS[coluna];
    }

    @Override
    public Object getValueAt(int linha, int coluna) {
        LinhaPedido item = linhas.get(linha);
        switch (coluna) {
            case 0:
                return item.getPedido().getId();
            case 1:
                return item.getPedido().getProduto();
            case 2:
                return item.getPedido().getQuantidade();
            case 3:
                return item.getStatus();
            default:
                throw new IllegalArgumentException("Coluna inexistente: " + coluna);
        }
    }
}
