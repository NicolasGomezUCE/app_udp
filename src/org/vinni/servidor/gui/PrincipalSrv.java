package org.vinni.servidor.gui;

import org.vinni.dto.MiDatagrama;
import javax.swing.*;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Author: Vinni (Modificado para Enrutamiento Privado)
 */
public class PrincipalSrv extends JFrame {

    private final int PORT = 12345;
    // Registro de clientes conectados (IP:PUERTO)
    private final Set<String> clientesConectados = new HashSet<>();

    public PrincipalSrv() {
        initComponents();
        this.mensajesTxt.setEditable(false);
    }

    private void initComponents() {
        this.setTitle("Servidor UDP - Router");
        bIniciar = new JButton("INICIAR SERVIDOR");
        jLabel1 = new JLabel("SERVIDOR UDP : PRIVADOS");
        mensajesTxt = new JTextArea();
        JScrollPane jScrollPane1 = new JScrollPane(mensajesTxt);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        bIniciar.setFont(new java.awt.Font("Segoe UI", 0, 18));
        bIniciar.setBounds(150, 50, 250, 40);
        bIniciar.addActionListener(evt -> iniciar());
        getContentPane().add(bIniciar);

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 14));
        jLabel1.setForeground(new java.awt.Color(204, 0, 0));
        jLabel1.setBounds(150, 10, 250, 17);
        getContentPane().add(jLabel1);

        mensajesTxt.setColumns(25);
        mensajesTxt.setRows(5);
        jScrollPane1.setBounds(20, 110, 500, 160);
        getContentPane().add(jScrollPane1);

        setSize(new java.awt.Dimension(570, 320));
        setLocationRelativeTo(null);
    }

    public void iniciar() {
        mensajesTxt.append("Servidor UDP iniciado. Esperando mensajes...\n");
        this.bIniciar.setEnabled(false);

        new Thread(() -> {
            try {
                DatagramSocket socketudp = new DatagramSocket(PORT);
                while (true) {
                    byte[] buf = new byte[1000];
                    DatagramPacket dp = new DatagramPacket(buf, buf.length);
                    socketudp.receive(dp);

                    // 1. Identificar al remitente
                    String remitente = dp.getAddress().getHostAddress() + ":" + dp.getPort();

                    // 2. Si es nuevo, lo agregamos y notificamos a todos la nueva lista
                    if (clientesConectados.add(remitente)) {
                        mensajesTxt.append("Nuevo cliente detectado: " + remitente + "\n");
                        difundirListaUsuarios(socketudp);
                    }

                    // 3. Procesar el contenido del mensaje
                    String contenido = new String(dp.getData(), 0, dp.getLength());

                    if (contenido.startsWith("TO:")) {
                        // Lógica Privada
                        int indexPipe = contenido.indexOf("|");
                        String destinoStr = contenido.substring(3, indexPipe);
                        String mensajeTexto = contenido.substring(indexPipe + 1);

                        enviarPrivado(socketudp, remitente, destinoStr, mensajeTexto);
                    }
                    else if (contenido.startsWith("ALL:")) {
                        // Lógica Multicast
                        String mensajeTexto = contenido.substring(4);
                        difundirMensaje(socketudp, remitente, mensajeTexto);
                    }
                }
            } catch (SocketException ex) {
                Logger.getLogger(PrincipalSrv.class.getName()).log(Level.SEVERE, null, ex);
            } catch (IOException ex) {
                Logger.getLogger(PrincipalSrv.class.getName()).log(Level.SEVERE, null, ex);
            }
        }).start();
    }

    private void enviarPrivado(DatagramSocket socket, String de, String para, String msg) throws IOException {
        String[] partes = para.split(":");
        String ipDestino = partes[0];
        int puertoDestino = Integer.parseInt(partes[1]);

        String mensajeFormateado = "Privado de [" + de + "]: " + msg;
        DatagramPacket paquete = MiDatagrama.crearDataG(ipDestino, puertoDestino, mensajeFormateado);

        socket.send(paquete);
        mensajesTxt.append("Ruta: " + de + " -> " + para + "\n");
    }

    private void difundirListaUsuarios(DatagramSocket socket) throws IOException {
        // Creamos una cadena con todos los clientes: LISTA:ip:port,ip:port...
        String listaStr = "LISTA:" + String.join(",", clientesConectados);

        for (String cli : clientesConectados) {
            String[] partes = cli.split(":");
            DatagramPacket p = MiDatagrama.crearDataG(partes[0], Integer.parseInt(partes[1]), listaStr);
            socket.send(p);
        }
    }
    private void difundirMensaje(DatagramSocket socket, String de, String msg) throws IOException {
        String formato = "Global de [" + de + "]: " + msg;
        mensajesTxt.append("Multicast de " + de + "\n");

        for (String cli : clientesConectados) {
            String[] partes = cli.split(":");
            DatagramPacket p = MiDatagrama.crearDataG(partes[0], Integer.parseInt(partes[1]), formato);
            socket.send(p);
        }
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new PrincipalSrv().setVisible(true));
    }

    private JButton bIniciar;
    private JLabel jLabel1;
    private JTextArea mensajesTxt;
}