import java.io.*; //para leer y escribir archivos
import java.util.*; //para usar estructuras de datos como ArrayList
import java.util.concurrent.*; //para manejo de threads y sincronización
import java.util.concurrent.atomic.AtomicIntegerArray; //para arrays thread-safe

//ESTRUCTURA para representar una arista del grafo
class Arista {
    int origen;
    int destino;
    int peso;
    
    public Arista(int origen, int destino, int peso) {
        this.origen = origen; //nodo de inicio
        this.destino = destino; //nodo de llegada
        this.peso = peso; //costo de la arista
    }
}

//ESTRUCTURA para almacenar métricas de rendimiento del algoritmo
class MetricasRendimiento {
    double tiempoEjecucion; 
    long memoriaUsadaMB; 
    long memoriaMaximaMB; 
    int numThreads;  
    int numNodos;  
    int numAristas;  
    int procesadoresDisponibles; 
    double speedup;  
    double eficiencia; 
    double tiempoSecuencial; 
}

//CLASE thread worker que procesa un subconjunto de aristas en paralelo
class WorkerThread extends Thread {
    private List<Arista> aristas; //lista completa de aristas
    private int inicio; //índice inicial del rango a procesar
    private int fin; //índice final del rango a procesar
    private AtomicIntegerArray distancias; //array thread-safe de distancias
    private int[] predecesores; //array de nodos predecesores
    private CountDownLatch latch; //sincronizador para esperar todos los threads
    private volatile boolean huboCambio; //indica si hubo actualizaciones
    
    public WorkerThread(List<Arista> aristas, int inicio, int fin,
                       AtomicIntegerArray distancias, int[] predecesores,
                       CountDownLatch latch) {
        this.aristas = aristas;
        this.inicio = inicio;
        this.fin = fin;
        this.distancias = distancias;
        this.predecesores = predecesores;
        this.latch = latch;
        this.huboCambio = false;
    }
    
    @Override
    public void run() {
        for (int i = inicio; i < fin; i++) { //recorre aristas asignadas
            Arista arista = aristas.get(i);
            int u = arista.origen;
            int v = arista.destino;
            int peso = arista.peso;
            
            int distU = distancias.get(u); //obtiene distancia actual del origen
            
            if (distU != Integer.MAX_VALUE) { //si el nodo origen es alcanzable
                int nuevaDistancia = distU + peso; //calcula nueva distancia
                int distActual = distancias.get(v);
                
                if (nuevaDistancia < distActual) { //si encontramos mejor camino
                    boolean actualizado = false;
                    
                    while (nuevaDistancia < distancias.get(v)) { //intenta actualizar
                        actualizado = distancias.compareAndSet(v, distancias.get(v), nuevaDistancia); //operación atómica
                        if (actualizado) {
                            synchronized(predecesores) { //bloquea para actualizar predecesor
                                if (nuevaDistancia <= distancias.get(v)) {
                                    predecesores[v] = u; //actualiza predecesor
                                    huboCambio = true; //marca que hubo cambio
                                }
                            }
                            break;
                        }
                    }
                }
            }
        }
        
        latch.countDown(); //señala que este thread terminó
    }
    
    public boolean huboCambio() {
        return huboCambio;
    }
}

//CLASE principal que implementa el algoritmo Bellman-Ford paralelo
public class Lab3_Lobos_Cornejo {
    private int numNodos; 
    private int nodoInicio; 
    private int nodoFin; 
    private List<Arista> aristas; 
    private AtomicIntegerArray distancias; //distancias mínimas thread-safe
    private int[] predecesores; //predecesores para reconstruir camino
    
    public Lab3_Lobos_Cornejo(int numNodos, int nodoInicio, int nodoFin) {
        this.numNodos = numNodos;
        this.nodoInicio = nodoInicio;
        this.nodoFin = nodoFin;
        this.aristas = new ArrayList<>();
        
        this.distancias = new AtomicIntegerArray(numNodos); //crea array atómico
        for (int i = 0; i < numNodos; i++) {
            this.distancias.set(i, Integer.MAX_VALUE); //inicializa en infinito
        }
        
        this.predecesores = new int[numNodos];
        Arrays.fill(this.predecesores, -1); //inicializa predecesores en -1
    }
    
    public void agregarArista(int origen, int destino, int peso) {
        aristas.add(new Arista(origen, destino, peso)); //añade arista al grafo
    }
    
    //funcion que ejecuta el algoritmo Bellman-Ford con múltiples threads
    public void ejecutarAlgoritmo(int numThreads) {
        distancias.set(nodoInicio, 0); //distancia al origen es 0
        int numAristas = aristas.size();
        
        for (int iteracion = 0; iteracion < numNodos - 1; iteracion++) { //N-1 iteraciones
            CountDownLatch latch = new CountDownLatch(numThreads); //sincronizador
            int aristasPerThread = numAristas / numThreads; //aristas por thread
            int aristasRestantes = numAristas % numThreads; //aristas sobrantes
            WorkerThread[] threads = new WorkerThread[numThreads]; //array de threads
            
            for (int i = 0; i < numThreads; i++) {
                int inicio = i * aristasPerThread + Math.min(i, aristasRestantes); //calcula rango
                int fin = inicio + aristasPerThread + (i < aristasRestantes ? 1 : 0);
                
                threads[i] = new WorkerThread(aristas, inicio, fin, 
                                             distancias, predecesores, latch); //crea thread
                threads[i].start(); //inicia ejecución del thread
            }
            
            try {
                latch.await(); //espera a que todos los threads terminen
            } catch (InterruptedException e) {
                System.err.println("Error: Thread interrumpido");
                e.printStackTrace();
            }
            
            boolean huboCambios = false;
            for (WorkerThread thread : threads) { //verifica si hubo cambios
                if (thread.huboCambio()) {
                    huboCambios = true;
                    break;
                }
            }
            
            if (!huboCambios) { //optimización: termina si no hubo cambios
                break;
            }
        }
    }
    
    //funcion que reconstruye el camino desde inicio hasta fin
    public List<Integer> reconstruirCamino() {
        List<Integer> camino = new ArrayList<>();
        
        if (distancias.get(nodoFin) == Integer.MAX_VALUE) { //no existe camino
            return camino;
        }
        
        int nodoActual = nodoFin;
        while (nodoActual != -1) { //retrocede desde fin hasta inicio
            camino.add(nodoActual);
            nodoActual = predecesores[nodoActual]; //sigue al predecesor
        }
        
        Collections.reverse(camino); //invierte para orden correcto
        return camino;
    }
    
    public int getDistancia(int nodo) {
        return distancias.get(nodo); //retorna distancia mínima al nodo
    }
    
    //FUNCION que lee el grafo desde un archivo de texto
    public static Lab3_Lobos_Cornejo leerGrafoDesdeArchivo(String nombreArchivo) {
        try {
            BufferedReader br = new BufferedReader(new FileReader(nombreArchivo)); //abre archivo
            
            int numNodos = Integer.parseInt(br.readLine().trim()); //lee número de nodos
            int nodoInicio = Integer.parseInt(br.readLine().trim()); //lee nodo inicial
            int nodoFin = Integer.parseInt(br.readLine().trim()); //lee nodo final
            
            Lab3_Lobos_Cornejo bf = new Lab3_Lobos_Cornejo(numNodos, nodoInicio, nodoFin);
            
            String linea;
            while ((linea = br.readLine()) != null) { //lee cada arista
                linea = linea.trim();
                if (linea.isEmpty()) continue; //ignora líneas vacías
                
                String[] partes = linea.split("\\s+"); //separa por espacios
                if (partes.length != 3) continue; //verifica formato
                
                int origen = Integer.parseInt(partes[0]);
                int destino = Integer.parseInt(partes[1]);
                int peso = Integer.parseInt(partes[2]);
                
                bf.agregarArista(origen, destino, peso); //agrega arista al grafo
            }
            
            br.close();
            return bf;
            
        } catch (FileNotFoundException e) {
            System.err.println("Error: Archivo no encontrado - " + nombreArchivo);
            return null;
        } catch (IOException e) {
            System.err.println("Error al leer el archivo: " + e.getMessage());
            return null;
        } catch (NumberFormatException e) {
            System.err.println("Error: Formato incorrecto en el archivo");
            return null;
        }
    }
    
    public static void mostrarEstadisticas(MetricasRendimiento m) {
        System.out.println("\n╔════════════════════════════════════════════════════════════╗");
        System.out.println("║        ESTADÍSTICAS DE RENDIMIENTO (JAVA THREADS)          ║");
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║ CONFIGURACIÓN DEL GRAFO                                    ║");
        System.out.printf("║   • Nodos:                    %4d                         ║%n", m.numNodos);
        System.out.printf("║   • Aristas:                  %4d                         ║%n", m.numAristas);
        System.out.printf("║   • Threads usados:           %4d                         ║%n", m.numThreads);
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║ TIEMPO DE EJECUCIÓN                                        ║");
        System.out.printf("║   • Tiempo total:       %10.6f segundos                ║%n", m.tiempoEjecucion);
        System.out.printf("║   • Tiempo (ms):          %10.3f milisegundos          ║%n", m.tiempoEjecucion * 1000);
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║ USO DE MEMORIA                                             ║");
        System.out.printf("║   • Memoria usada:           %5.2f MB                      ║%n", (double)m.memoriaUsadaMB);
        System.out.printf("║   • Memoria máxima JVM:   %7d MB                       ║%n", m.memoriaMaximaMB);
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║ PARALELISMO                                                ║");
        if (m.numThreads > 1 && m.tiempoSecuencial > 0) {
            System.out.printf("║   • Tiempo secuencial:  %10.6f segundos            ║%n", m.tiempoSecuencial);
            System.out.printf("║   • Speedup:            %10.4fx                        ║%n", m.speedup);
            System.out.printf("║   • Eficiencia:         %10.2f %%                      ║%n", m.eficiencia * 100);
        } else {
            System.out.println("║   • Modo:               Secuencial (1 thread)              ║");
        }
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║ MÉTRICAS DE EFICIENCIA                                     ║");
        
        double tiempoPorNodo = m.tiempoEjecucion / m.numNodos; //tiempo promedio por nodo
        double tiempoPorArista = m.tiempoEjecucion / m.numAristas; //tiempo promedio por arista
        double memoriaPorNodo = (double)m.memoriaUsadaMB / m.numNodos; //memoria por nodo
        
        System.out.printf("║   • Tiempo/Nodo:        %.2e segundos                  ║%n", tiempoPorNodo);
        System.out.printf("║   • Tiempo/Arista:      %.2e segundos                  ║%n", tiempoPorArista);
        System.out.printf("║   • Memoria/Nodo:       %.4f MB                          ║%n", memoriaPorNodo);
        System.out.println("╚════════════════════════════════════════════════════════════╝");
    }
    
    //funcion que guarda resultados y métricas en archivo de texto
    public static void escribirResultado(String nombreArchivo, List<Integer> camino,
                                        int distanciaTotal, MetricasRendimiento m) {
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(nombreArchivo)); //crea archivo
            
            bw.write("Distancia total: ");
            if (distanciaTotal == Integer.MAX_VALUE) {
                bw.write("INFINITO (no existe camino)");
            } else {
                bw.write(String.valueOf(distanciaTotal));
            }
            bw.newLine();
            
            bw.write("Camino: ");
            if (camino.isEmpty()) {
                bw.write("No existe camino");
            } else {
                for (int i = 0; i < camino.size(); i++) {
                    bw.write(String.valueOf(camino.get(i)));
                    if (i < camino.size() - 1) {
                        bw.write(" -> ");
                    }
                }
            }
            bw.newLine();
            
            bw.newLine();
            bw.write("=== METRICAS DE RENDIMIENTO ===");
            bw.newLine();
            bw.write(String.format("Tiempo de ejecucion: %.6f segundos", m.tiempoEjecucion));
            bw.newLine();
            bw.write(String.format("Tiempo (ms): %.3f milisegundos", m.tiempoEjecucion * 1000));
            bw.newLine();
            bw.write(String.format("Memoria usada: %d MB", m.memoriaUsadaMB));
            bw.newLine();
            bw.write(String.format("Memoria maxima JVM: %d MB", m.memoriaMaximaMB));
            bw.newLine();
            bw.write(String.format("Threads utilizados: %d", m.numThreads));
            bw.newLine();
            bw.write(String.format("Procesadores disponibles: %d", m.procesadoresDisponibles));
            bw.newLine();
            bw.write(String.format("Nodos del grafo: %d", m.numNodos));
            bw.newLine();
            bw.write(String.format("Aristas del grafo: %d", m.numAristas));
            bw.newLine();
            
            if (m.numThreads > 1 && m.tiempoSecuencial > 0) { //si hay métricas de paralelismo
                bw.newLine();
                bw.write("=== METRICAS DE PARALELISMO ===");
                bw.newLine();
                bw.write(String.format("Tiempo secuencial: %.6f segundos", m.tiempoSecuencial));
                bw.newLine();
                bw.write(String.format("Speedup: %.4fx", m.speedup));
                bw.newLine();
                bw.write(String.format("Eficiencia: %.2f%%", m.eficiencia * 100));
                bw.newLine();
            }
            
            bw.newLine();
            bw.write("=== EFICIENCIA ===");
            bw.newLine();
            
            double tiempoPorNodo = m.tiempoEjecucion / m.numNodos;
            double tiempoPorArista = m.tiempoEjecucion / m.numAristas;
            double memoriaPorNodo = (double)m.memoriaUsadaMB / m.numNodos;
            
            bw.write(String.format("Tiempo por nodo: %.6e segundos", tiempoPorNodo));
            bw.newLine();
            bw.write(String.format("Tiempo por arista: %.6e segundos", tiempoPorArista));
            bw.newLine();
            bw.write(String.format("Memoria por nodo: %.4f MB", memoriaPorNodo));
            bw.newLine();
            
            bw.close();
            
        } catch (IOException e) {
            System.err.println("Error al escribir el archivo de salida: " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        if (args.length < 1) { //verifica argumentos
            System.err.println("Uso: java Lab3_Lobos_Cornejo <archivo_entrada> [num_threads]");
            return;
        }
        
        String nombreArchivo = args[0];
        int numProcesosSistema = Runtime.getRuntime().availableProcessors(); //detecta núcleos CPU
        int numThreads = (args.length >= 2) ? Integer.parseInt(args[1]) : numProcesosSistema; //usa arg o detecta auto
        
        if (numThreads <= 0) numThreads = 1; //mínimo 1 thread
        
        if (args.length < 2) {
            System.out.println("Detectados " + numProcesosSistema + " procesadores en el sistema");
            System.out.println("Usando " + numThreads + " threads automáticamente");
        }
        
        System.out.println("\n╔════════════════════════════════════════════════════════════╗");
        System.out.println("║   ALGORITMO BELLMAN-FORD PARALELO (JAVA THREADS)           ║");
        System.out.println("╚════════════════════════════════════════════════════════════╝");
        
        System.out.println("\n[1/4] Leyendo grafo desde " + nombreArchivo + "...");
        
        Lab3_Lobos_Cornejo bf = leerGrafoDesdeArchivo(nombreArchivo); //carga grafo
        
        if (bf == null) {
            System.err.println("Error al cargar el grafo");
            return;
        }
        
        System.out.println("      ✓ Grafo cargado exitosamente");
        System.out.println("      • Nodos: " + bf.numNodos);
        System.out.println("      • Aristas: " + bf.aristas.size());
        System.out.println("      • Ruta: " + bf.nodoInicio + " → " + bf.nodoFin);
        
        System.out.println("\n[2/4] Configurando paralelización...");
        System.out.println("      • Procesadores detectados: " + numProcesosSistema);
        System.out.println("      • Threads a utilizar: " + numThreads);
        
        Runtime runtime = Runtime.getRuntime();
        
        System.gc(); //fuerza recolección de basura
        try {
            Thread.sleep(100); //espera a que termine GC
        } catch (InterruptedException e) {
            //ignora
        }
        
        long memoriaAntesBytes = runtime.totalMemory() - runtime.freeMemory(); //memoria antes
        
        System.out.println("\n[3/4] Ejecutando algoritmo Bellman-Ford...");
        
        long inicio = System.nanoTime(); //marca tiempo inicial
        bf.ejecutarAlgoritmo(numThreads); //ejecuta algoritmo
        long fin = System.nanoTime(); //marca tiempo final
        
        double tiempoEjecucion = (fin - inicio) / 1_000_000_000.0; //convierte a segundos
        
        System.out.println("      ✓ Algoritmo completado");
        
        long memoriaDespuesBytes = runtime.totalMemory() - runtime.freeMemory(); //memoria después
        
        long memoriaUsadaBytes = memoriaDespuesBytes - memoriaAntesBytes; //calcula diferencia
        long memoriaUsadaMB;
        
        if (memoriaUsadaBytes < 0) { //si hubo GC durante ejecución
            memoriaUsadaMB = memoriaDespuesBytes / (1024 * 1024);
        } else {
            memoriaUsadaMB = memoriaUsadaBytes / (1024 * 1024);
        }
        
        if (memoriaUsadaMB < 1) { //valor mínimo razonable
            memoriaUsadaMB = memoriaDespuesBytes / (1024 * 1024);
            if (memoriaUsadaMB < 1) memoriaUsadaMB = 1;
        }
        
        System.out.println("\n[4/4] Reconstruyendo camino óptimo...");
        
        List<Integer> camino = bf.reconstruirCamino(); //obtiene camino
        int distanciaTotal = bf.getDistancia(bf.nodoFin); //obtiene distancia final
        
        System.out.println("      ✓ Camino encontrado");
        
        MetricasRendimiento metricas = new MetricasRendimiento();
        metricas.tiempoEjecucion = tiempoEjecucion;
        metricas.memoriaUsadaMB = memoriaUsadaMB;
        metricas.memoriaMaximaMB = runtime.maxMemory() / (1024 * 1024); //memoria máxima JVM
        metricas.numThreads = numThreads;
        metricas.numNodos = bf.numNodos;
        metricas.numAristas = bf.aristas.size();
        metricas.procesadoresDisponibles = numProcesosSistema;
        
        if (numThreads > 1) { //si es ejecución paralela
            metricas.tiempoSecuencial = 0.0; //requiere ejecución previa con 1 thread
            metricas.speedup = 0.0;
            metricas.eficiencia = 0.0;
        } else { //ejecución secuencial
            metricas.tiempoSecuencial = tiempoEjecucion;
            metricas.speedup = 1.0;
            metricas.eficiencia = 1.0;
        }
        
        System.out.println("\n╔════════════════════════════════════════════════════════════╗");
        System.out.println("║                    RESULTADO DEL CAMINO                    ║");
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.print("║ Distancia total: ");
        if (distanciaTotal == Integer.MAX_VALUE) {
            System.out.println("INFINITO (no existe camino)              ║");
        } else {
            System.out.printf("%9d                                 ║%n", distanciaTotal);
        }
        
        System.out.println("║                                                            ║");
        System.out.println("║ Camino encontrado:                                         ║");
        System.out.print("   ║   ");
        
        if (camino.isEmpty()) {
            System.out.println("No existe camino                                     ║");
        } else {
            StringBuilder caminoStr = new StringBuilder();
            for (int i = 0; i < camino.size(); i++) {
                caminoStr.append(camino.get(i));
                if (i < camino.size() - 1) {
                    caminoStr.append(" → ");
                }
            }
            
            String caminoFinal = caminoStr.toString();
            System.out.print(caminoFinal);
            
            int espacios = 54 - caminoFinal.length(); //calcula padding
            for (int i = 0; i < espacios; i++) {
                System.out.print(" ");
            }
            System.out.println("║");
        }
        
        System.out.println("╚════════════════════════════════════════════════════════════╝");
        
        escribirResultado("salidaThread.txt", camino, distanciaTotal, metricas); //guarda en archivo
        System.out.println("\nResultados y métricas guardados en salidaThread.txt");
        
        mostrarEstadisticas(metricas); //muestra estadísticas
        
        System.out.println("\nResultados guardados en salidaThread.txt");
    }
}