import java.util.concurrent.*;
import java.util.Random;
import java.util.Queue;
import java.util.LinkedList;

public class BarberiaCorrigida {
    // Constantes de configuração
    private static final int NUM_BARBEIROS = 2;
    private static final int CAPACIDADE_FILA = 10;
    private static final int TEMPO_CORTE_MIN = 5000;  // 5 segundos
    private static final int TEMPO_CORTE_MAX = 10000; // 10 segundos
    private static final int TEMPO_CHEGADA_MIN = 3000; // 3 segundos
    private static final int TEMPO_CHEGADA_MAX = 7000; // 7 segundos

    // Mecanismos de sincronização
    private static Semaphore semaforoBarbeiros = new Semaphore(NUM_BARBEIROS, true);
    private static Semaphore semaforoClientes = new Semaphore(0, true);
    private static Semaphore mutex = new Semaphore(1, true);
    private static Queue<Integer> filaEspera = new LinkedList<>();
    private static Random random = new Random();
    private static int contadorClientes = 0;

    static class Barbeiro extends Thread {
        private int id;

        public Barbeiro(int id) {
            this.id = id;
        }

        @Override
        public void run() {
            while (true) {
                try {
                    semaforoClientes.acquire(); // Espera por cliente
                    mutex.acquire();

                    int clienteId = filaEspera.remove();
                    int tamanhoFila = filaEspera.size();

                    mutex.release();

                    // Tempo de corte (5-10 segundos)
                    int tempoCorte = TEMPO_CORTE_MIN + random.nextInt(TEMPO_CORTE_MAX - TEMPO_CORTE_MIN);
                    System.out.printf("[Barbeiro %d] Atendendo cliente %d (Fila: %d)%n",
                            id, clienteId, tamanhoFila);

                    Thread.sleep(tempoCorte);

                    System.out.printf("[Barbeiro %d] Terminou cliente %d (%.1fs)%n",
                            id, clienteId, tempoCorte/1000.0);

                    semaforoBarbeiros.release(); // Barbeiro livre
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    static class Cliente extends Thread {
        private int id;

        public Cliente(int id) {
            this.id = id;
        }

        @Override
        public void run() {
            try {
                mutex.acquire();

                if (filaEspera.size() < CAPACIDADE_FILA) {
                    filaEspera.add(id);
                    int tamanhoFila = filaEspera.size();

                    System.out.printf("[Chegada] Cliente %d entrou (Fila: %d)%n", id, tamanhoFila);

                    if (tamanhoFila == CAPACIDADE_FILA) {
                        System.out.println("[ATENÇÃO] Fila cheia!");
                    }

                    mutex.release();
                    semaforoClientes.release(); // Notifica barbeiro
                } else {
                    System.out.printf("[Chegada] Cliente %d foi embora (Fila cheia)%n", id);
                    mutex.release();
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("=== BARBEARIA ABERTA ===");
        System.out.println("Barbeiros: " + NUM_BARBEIROS);
        System.out.println("Cadeiras de espera: " + CAPACIDADE_FILA);
        System.out.printf("Tempo de corte: %.1fs-%.1fs%n", TEMPO_CORTE_MIN/1000.0, TEMPO_CORTE_MAX/1000.0);
        System.out.printf("Intervalo clientes: %.1fs-%.1fs%n%n", TEMPO_CHEGADA_MIN/1000.0, TEMPO_CHEGADA_MAX/1000.0);

        // Inicia barbeiros
        for (int i = 1; i <= NUM_BARBEIROS; i++) {
            new Barbeiro(i).start();
        }

        // Gerador de clientes independente
        new Thread(() -> {
            while (true) {
                try {
                    // Intervalo aleatório entre 4-6 segundos
                    int intervalo = TEMPO_CHEGADA_MIN + random.nextInt(TEMPO_CHEGADA_MAX - TEMPO_CHEGADA_MIN);
                    Thread.sleep(intervalo);

                    new Cliente(++contadorClientes).start();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
}