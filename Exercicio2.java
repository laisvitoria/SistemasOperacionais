import java.util.concurrent.*;
import java.util.concurrent.locks.*;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;

public class DatabaseManager {
    // Estrutura para armazenar os dados
    private final Map<Integer, String> database = new HashMap<>();

    // Mecanismos de controle de concorrência
    private final Lock writeLock = new ReentrantLock(true); // Lock justo para escritas
    private final Semaphore readSemaphore = new Semaphore(10, true); // Máximo 10 leituras
    private final Condition noReadersCondition = writeLock.newCondition();
    private volatile int activeReaders = 0;
    private final Random random = new Random();

    // Operação de Leitura (Read)
    public String read(int id) throws InterruptedException {
        // Registra tentativa de leitura
        System.out.println("[READ] Cliente " + id + " solicitando leitura...");

        // Verifica se está bloqueado por limite de leituras
        if (readSemaphore.availablePermits() == 0) {
            System.out.println("[BLOCK] Leitura " + id + " bloqueada - máximo de 10 leituras simultâneas atingido");
        }

        readSemaphore.acquire(); // Pode bloquear aqui se já houver 10 leituras

        writeLock.lock();
        try {
            activeReaders++;
            System.out.println("[START] Leitura " + id + " iniciada (" + activeReaders + "/10 leituras ativas)");
        } finally {
            writeLock.unlock();
        }

        try {
            // Simula tempo de processamento da leitura
            Thread.sleep(100 + random.nextInt(400));

            // Operação real de leitura
            String data;
            synchronized (database) {
                data = database.getOrDefault(id, "Dado não encontrado");
            }

            return "[SUCCESS] Leitura ID " + id + ": " + data;
        } finally {
            writeLock.lock();
            try {
                activeReaders--;
                System.out.println("[END] Leitura " + id + " concluída (" + activeReaders + "/10 leituras ativas)");

                if (activeReaders == 0) {
                    noReadersCondition.signal();
                    System.out.println("[SIGNAL] Sem leitores ativos - escritas liberadas");
                }
            } finally {
                writeLock.unlock();
            }
            readSemaphore.release();
        }
    }

    // Operação de Escrita (Create, Update, Delete)
    private void writeOperation(String operation, int id, String data) throws InterruptedException {
        System.out.println("[WRITE] " + operation + " ID " + id + " solicitada...");

        writeLock.lock();
        try {
            // Verifica se precisa esperar leituras concluírem
            if (activeReaders > 0) {
                System.out.println("[BLOCK] " + operation + " ID " + id + " bloqueada - " +
                        activeReaders + " leitura(s) em andamento");
            }

            while (activeReaders > 0) {
                noReadersCondition.await();
            }

            System.out.println("[START] " + operation + " ID " + id + " iniciada (leituras bloqueadas)");

            // Simula tempo de processamento da escrita
            Thread.sleep(200 + random.nextInt(800));

            // Executa a operação no banco de dados
            synchronized (database) {
                switch (operation) {
                    case "CREATE":
                        if (database.containsKey(id)) {
                            throw new IllegalStateException("ID já existe");
                        }
                        database.put(id, data);
                        break;
                    case "UPDATE":
                        if (!database.containsKey(id)) {
                            throw new IllegalStateException("ID não encontrado");
                        }
                        database.put(id, data);
                        break;
                    case "DELETE":
                        if (!database.containsKey(id)) {
                            throw new IllegalStateException("ID não encontrado");
                        }
                        database.remove(id);
                        break;
                }
            }

            System.out.println("[SUCCESS] " + operation + " ID " + id + " concluída");
        } finally {
            writeLock.unlock();
            System.out.println("[RELEASE] Leituras liberadas após " + operation + " ID " + id);
        }
    }

    // Métodos CRUD
    public String create(int id, String data) throws InterruptedException {
        writeOperation("CREATE", id, data);
        return "CREATE success: ID " + id;
    }

    public String update(int id, String newData) throws InterruptedException {
        writeOperation("UPDATE", id, newData);
        return "UPDATE success: ID " + id;
    }

    public String delete(int id) throws InterruptedException {
        writeOperation("DELETE", id, null);
        return "DELETE success: ID " + id;
    }

    // Programa de teste
    public static void main(String[] args) {
        final DatabaseManager db = new DatabaseManager();
        final int NUM_OPERATIONS = 30;

        // Popula o banco com alguns dados iniciais
        try {
            db.create(1, "Dado inicial 1");
            db.create(2, "Dado inicial 2");
            db.create(3, "Dado inicial 3");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Cria threads para operações concorrentes
        for (int i = 0; i < NUM_OPERATIONS; i++) {
            final int opId = i;
            new Thread(() -> {
                try {
                    if (db.random.nextBoolean()) { // 50% chance de leitura
                        System.out.println(db.read(opId % 3 + 1)); // Lê IDs 1-3
                    } else { // 50% chance de escrita
                        String[] operations = {"CREATE", "UPDATE", "DELETE"};
                        String op = operations[db.random.nextInt(operations.length)];

                        try {
                            switch (op) {
                                case "CREATE":
                                    System.out.println(db.create(opId + 10, "Novo dado " + opId));
                                    break;
                                case "UPDATE":
                                    System.out.println(db.update(opId % 3 + 1, "Dado atualizado " + opId));
                                    break;
                                case "DELETE":
                                    System.out.println(db.delete(opId % 3 + 1));
                                    break;
                            }
                        } catch (IllegalStateException e) {
                            System.out.println("[ERROR] " + e.getMessage());
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();

            // Intervalo aleatório entre operações
            try {
                Thread.sleep(db.random.nextInt(200));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}