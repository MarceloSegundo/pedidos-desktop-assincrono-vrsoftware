package br.com.pedidos.desktop.ui;

import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.model.Pedido;
import br.com.pedidos.desktop.model.TextosStatus;
import br.com.pedidos.desktop.polling.StatusListener;
import br.com.pedidos.desktop.polling.StatusPoller;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/** Janela principal: envia pedidos e acompanha o status de cada um. */
public class PedidosFrame extends JFrame implements StatusListener {

    private static final String PRONTO = "Pronto";

    private final transient PedidoApiClient api;
    private final transient StatusPoller poller;
    private final PedidoTableModel tabela = new PedidoTableModel();
    private final JTextField campoProduto = new JTextField(20);
    private final JTextField campoQuantidade = new JTextField(6);
    private final JLabel barraDeStatus = new JLabel(PRONTO);

    public PedidosFrame(PedidoApiClient api) {
        super("Pedidos");
        this.api = api;
        this.poller = new StatusPoller(api, this, SwingUtilities::invokeLater);

        add(criarFormulario(), BorderLayout.NORTH);
        add(new JScrollPane(criarTabela()), BorderLayout.CENTER);
        barraDeStatus.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(barraDeStatus, BorderLayout.SOUTH);

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(850, 450);
        setLocationRelativeTo(null);
        poller.iniciar();
    }

    /** Sem parar o poller, a aplicação continuaria consultando depois de fechada. */
    @Override
    public void dispose() {
        poller.parar();
        super.dispose();
    }

    @Override
    public void statusAtualizado(UUID id, String status) {
        tabela.atualizarStatus(id, status);
    }

    @Override
    public void servidorIndisponivel(String mensagem) {
        barraDeStatus.setText(mensagem);
    }

    @Override
    public void servidorDisponivel() {
        barraDeStatus.setText(PRONTO);
    }

    private JPanel criarFormulario() {
        JButton botaoEnviar = new JButton("Enviar Pedido");
        botaoEnviar.addActionListener(evento -> enviarPedido());
        getRootPane().setDefaultButton(botaoEnviar);

        JPanel formulario = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        formulario.add(new JLabel("Produto:"));
        formulario.add(campoProduto);
        formulario.add(new JLabel("Quantidade:"));
        formulario.add(campoQuantidade);
        formulario.add(botaoEnviar);
        return formulario;
    }

    private JTable criarTabela() {
        JTable componente = new JTable(tabela);
        int[] larguras = {270, 220, 80, 240};
        for (int coluna = 0; coluna < larguras.length; coluna++) {
            componente.getColumnModel().getColumn(coluna).setPreferredWidth(larguras[coluna]);
        }
        return componente;
    }

    private void enviarPedido() {
        Pedido pedido;
        try {
            pedido = FormularioPedido.criarPedido(campoProduto.getText(), campoQuantidade.getText());
        } catch (EntradaInvalidaException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        tabela.adicionar(pedido, TextosStatus.AGUARDANDO);
        limparFormulario();
        new EnvioPedidoWorker(api, pedido,
                () -> poller.acompanhar(pedido.getId()),
                mensagem -> envioFalhou(pedido, mensagem)).execute();
    }

    private void limparFormulario() {
        campoProduto.setText("");
        campoQuantidade.setText("");
        campoProduto.requestFocusInWindow();
    }

    /** O diálogo bloqueia quem o abre; com invokeLater, ele não segura o fim dos outros workers. */
    private void envioFalhou(Pedido pedido, String mensagem) {
        tabela.atualizarStatus(pedido.getId(), TextosStatus.ERRO_ENVIO);
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this, mensagem, "Pedido não enviado", JOptionPane.ERROR_MESSAGE));
    }
}
