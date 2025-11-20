import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class Exercicio1 {

    
    public static class ThreadSafeArrayList<T> {
        private final List<T> list = new ArrayList<>();
        private final Object lock = new Object();

        public void add(T element) {
            synchronized (lock) {
                list.add(element);
            }
        }

        public boolean remove(T element) {
            synchronized (lock) {
                return list.remove(element);
            }
        }

        public T get(int index) {
            synchronized (lock) {
                return list.get(index);
            }
        }

        public int size() {
            synchronized (lock) {
                return list.size();
            }
        }

        /** Devolve uma cópia protegida para leitura externa. */
        public List<T> getAll() {
            synchronized (lock) {
                return new ArrayList<>(list);
            }
        }
    }

    /* ----------- FUNÇÃO DE USO / DEMONSTRAÇÃO ----------- */
    public static void executarDemo() throws InterruptedException {
        ThreadSafeArrayList<Integer> tsList = new ThreadSafeArrayList<>();
        int qtdThreads = 4;
        int opPorThread = 5;
        Thread[] threads = new Thread[qtdThreads];
        Random rng = new Random();

        // Cada thread realiza algumas inserções e remoções
        for (int i = 0; i < qtdThreads; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < opPorThread; j++) {
                    int n = rng.nextInt(100);
                    tsList.add(n);
                    // Remover aleatoriamente 50 % das vezes
                    if (rng.nextBoolean()) {
                        tsList.remove(Integer.valueOf(n));
                    }
                }
            }, "Worker-" + i);
            threads[i].start();
        }

        // Aguarda todas as threads terminarem
        for (Thread t : threads) {
            t.join();
        }

        // Resultado final
        System.out.println("Tamanho final: " + tsList.size());
        System.out.println("Conteúdo: " + tsList.getAll());
    }

    public static void main(String[] args) throws InterruptedException {
        executarDemo();
    }
}