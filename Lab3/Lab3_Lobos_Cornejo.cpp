#include <iostream> 
#include <fstream> //para leer y escribir archivos del sistema
#include <vector> //para usar arreglos dinámicos y almacenar aristas
#include <string>
#include <sstream> 
#include <climits> //para usar INT_MAX que representa infinito
#include <algorithm> //para enlazar caminos y manipular vectores
#include <iomanip> //para formatear salida
#include <unistd.h> //para llamadas al sistema POSIX como fork()
#include <sys/wait.h> // esperar procesos hijos con waitpid()
#include <sys/time.h> //para medir tiempo de ejecución
#include <sys/resource.h> //para obtener uso de recursos del proceso
#include <cstring>
#include <ctime> //para funciones de tiempo

using namespace std;

//ESTRUCTURA que representa una arista en el grafo
struct Arista {
    int origen, destino, peso; //nodo de inicio, nodo de llegada, costo de la arista
};

//ESTRUCTURA para almacenar los resultados del algoritmo Bellman-Ford
struct Resultado {
    vector<int> distancias, predecesores; //distancias mínimas desde origen, nodos previos en el camino óptimo
};

//ESTRUCTURA para almacenar todas las métricas de rendimiento del programa
struct MetricasRendimiento {
    double tiempoEjecucion, memoriaMB, speedup, eficiencia, tiempoSecuencial; //métricas de tiempo y paralelismo
    long memoriaMaximaKB, faltasPaginaMenores, faltasPaginaMayores; //métricas de uso de memoria RAM
    long cambiosContextoVol, cambiosContextoInvol; //cambios de ejecución del CPU entre procesos
    int numProcesos, numNodos, numAristas; //configuración del grafo y procesos
};

//FUNCION que obtiene el uso actual de memoria en KB del proceso
long obtenerUsoMemoria() {
    long mem = 0;
    ifstream stat("/proc/self/status"); //abre archivo del sistema con info del proceso
    string linea;
    while (getline(stat, linea)) {
        if (linea.find("VmRSS:") == 0) { //busca línea con memoria residente usada
            stringstream(linea.substr(6)) >> mem; //extrae el valor numérico
            break;
        }
    }
    return mem;
}

//FUNCION que obtiene métricas de recursos del proceso desde el kernel
struct rusage obtenerMetricasRecursos() {
    struct rusage uso; //estructura con información de recursos
    getrusage(RUSAGE_SELF, &uso); //obtiene estadísticas del proceso actual
    return uso;
}

//FUNCION que muestra estadísticas detalladas de rendimiento en consola
void mostrarEstadisticas(const MetricasRendimiento& m) {
    cout << "\n╔════════════════════════════════════════════════════════════╗" << endl;
    cout << "║          ESTADÍSTICAS DE RENDIMIENTO (C++ FORK)            ║" << endl;
    cout << "╠════════════════════════════════════════════════════════════╣" << endl;
    cout << "║ CONFIGURACIÓN                                              ║" << endl;
    cout << "║   Nodos:              " << setw(10) << m.numNodos << "                           ║" << endl;
    cout << "║   Aristas:            " << setw(10) << m.numAristas << "                           ║" << endl;
    cout << "║   Procesos:           " << setw(10) << m.numProcesos << "                           ║" << endl;
    cout << "╠════════════════════════════════════════════════════════════╣" << endl;
    cout << "║ TIEMPO                                                     ║" << endl;
    cout << "║   Total:              " << fixed << setprecision(6) << setw(10) << m.tiempoEjecucion << " segundos                  ║" << endl;
    cout << "║   Milisegundos:       " << fixed << setprecision(3) << setw(10) << m.tiempoEjecucion * 1000 << " ms                        ║" << endl;
    cout << "╠════════════════════════════════════════════════════════════╣" << endl;
    cout << "║ MEMORIA                                                    ║" << endl;
    cout << "║   RSS:                " << fixed << setprecision(2) << setw(10) << m.memoriaMB << " MB                        ║" << endl;
    cout << "║   KB:                 " << setw(10) << m.memoriaMaximaKB << " KB                        ║" << endl;
    cout << "╠════════════════════════════════════════════════════════════╣" << endl;
    cout << "║ PARALELISMO                                                ║" << endl;
    if (m.numProcesos > 1 && m.tiempoSecuencial > 0) {
        cout << "║   Tiempo secuencial:  " << fixed << setprecision(6) << setw(10) << m.tiempoSecuencial << " segundos             ║" << endl;
        cout << "║   Speedup:            " << fixed << setprecision(4) << setw(10) << m.speedup << "x                        ║" << endl;
        cout << "║   Eficiencia:         " << fixed << setprecision(2) << setw(10) << m.eficiencia * 100 << " %                      ║" << endl;
    } else {
        cout << "║   Modo:               Secuencial (1 proceso)               ║" << endl;
    }
    cout << "╠════════════════════════════════════════════════════════════╣" << endl;
    cout << "║ SISTEMA                                                    ║" << endl;
    cout << "║   Faltas pag menor:   " << setw(10) << m.faltasPaginaMenores << "                           ║" << endl;
    cout << "║   Faltas pag mayor:   " << setw(10) << m.faltasPaginaMayores << "                           ║" << endl;
    cout << "║   Cambios ctx vol:    " << setw(10) << m.cambiosContextoVol << "                           ║" << endl;
    cout << "║   Cambios ctx invol:  " << setw(10) << m.cambiosContextoInvol << "                           ║" << endl;
    cout << "╚════════════════════════════════════════════════════════════╝" << endl;
}

//FUNCION que lee la estructura del grafo desde un archivo de texto
bool leerGrafo(const string& nombreArchivo, int& numNodos, int& nodoInicio, 
               int& nodoFin, vector<Arista>& aristas) {
    ifstream archivo(nombreArchivo); //abre el archivo para lectura
    
    if (!archivo.is_open()) { //verifica si el archivo existe
        cerr << "Error: No se pudo abrir el archivo " << nombreArchivo << endl;
        return false;
    }
    
    archivo >> numNodos >> nodoInicio >> nodoFin; //lee primera línea con configuración
    
    int origen, destino, peso;
    while (archivo >> origen >> destino >> peso) { //lee cada arista del grafo
        Arista arista;
        arista.origen = origen;
        arista.destino = destino;
        arista.peso = peso;
        aristas.push_back(arista); //agrega arista al vector
    }
    
    archivo.close();
    return true;
}

//FUNCION que procesa un subconjunto de aristas en un proceso hijo
void procesarSubconjuntoAristas(const vector<Arista>& aristas, int inicio, int fin,
                               const vector<int>& distancias, int pipe) {
    vector<int> actualizaciones; //almacena las actualizaciones de distancias
    
    for (int i = inicio; i < fin; i++) { //recorre aristas asignadas a este proceso
        const auto& a = aristas[i];
        if (distancias[a.origen] != INT_MAX && //verifica que origen sea alcanzable
            distancias[a.origen] + a.peso < distancias[a.destino]) { //verifica si hay mejora
            actualizaciones.insert(actualizaciones.end(), 
                                 {a.destino, distancias[a.origen] + a.peso, a.origen}); //guarda actualización
        }
    }
    
    if (!actualizaciones.empty()) { //si hay actualizaciones
        write(pipe, actualizaciones.data(), actualizaciones.size() * sizeof(int)); //envía por pipe al padre
    }
    int fin_senal = -1; //señal de fin de datos
    write(pipe, &fin_senal, sizeof(int)); //envía señal de terminación
}

//FUNCION principal que implementa Bellman-Ford paralelo con procesos fork
Resultado bellmanFordParalelo(int numNodos, int nodoInicio, 
                               const vector<Arista>& aristas, int numProcesos) {
    Resultado resultado;
    resultado.distancias.resize(numNodos, INT_MAX); //inicializa distancias en infinito
    resultado.predecesores.resize(numNodos, -1); //inicializa predecesores en -1
    resultado.distancias[nodoInicio] = 0; //distancia al origen es 0
    
    int numAristas = aristas.size();
    
    for (int iteracion = 0; iteracion < numNodos - 1; iteracion++) { //N-1 iteraciones
        int pipes[numProcesos][2]; //pipes para comunicación entre procesos
        vector<pid_t> pids(numProcesos); //almacena IDs de procesos hijos
        
        int aristasPerProceso = numAristas / numProcesos; //aristas por proceso
        int aristasRestantes = numAristas % numProcesos; //aristas sobrantes
        
        for (int i = 0; i < numProcesos; i++) {
            if (pipe(pipes[i]) == -1) { //crea pipe para comunicación
                cerr << "Error al crear pipe" << endl;
                exit(1);
            }
            
            int inicio = i * aristasPerProceso + min(i, aristasRestantes); //calcula rango de aristas
            int fin = inicio + aristasPerProceso + (i < aristasRestantes ? 1 : 0);
            
            pids[i] = fork(); //crea proceso hijo
            
            if (pids[i] == -1) { //error al crear proceso
                cerr << "Error al crear proceso hijo" << endl;
                exit(1);
            }
            else if (pids[i] == 0) { //código del proceso hijo
                close(pipes[i][0]); //cierra lectura del pipe
                procesarSubconjuntoAristas(aristas, inicio, fin, 
                                          resultado.distancias, pipes[i][1]); //procesa aristas
                close(pipes[i][1]);
                exit(0); //termina proceso hijo
            }
            else { //código del proceso padre
                close(pipes[i][1]); //cierra escritura del pipe
            }
        }
        
        for (int i = 0; i < numProcesos; i++) { //lee resultados de cada hijo
            int buffer[3];
            
            while (true) {
                ssize_t bytesLeidos = read(pipes[i][0], buffer, sizeof(int)); //lee datos del pipe
                
                if (bytesLeidos <= 0) break; //no hay más datos
                if (buffer[0] == -1) break; //señal de fin
                
                read(pipes[i][0], &buffer[1], sizeof(int)); //lee nueva distancia
                read(pipes[i][0], &buffer[2], sizeof(int)); //lee predecesor
                
                int nodo = buffer[0];
                int nuevaDistancia = buffer[1];
                int predecesor = buffer[2];
                
                if (nuevaDistancia < resultado.distancias[nodo]) { //actualiza si es mejor
                    resultado.distancias[nodo] = nuevaDistancia;
                    resultado.predecesores[nodo] = predecesor;
                }
            }
            
            close(pipes[i][0]); //cierra lectura del pipe
        }
        
        for (int i = 0; i < numProcesos; i++) {
            waitpid(pids[i], NULL, 0); //espera a que termine cada hijo
        }
    }
    
    return resultado;
}

//FUNCION que reconstruye el camino óptimo desde inicio hasta fin
vector<int> reconstruirCamino(const vector<int>& predecesores, int nodoInicio, int nodoFin) {
    vector<int> camino;
    
    if (predecesores[nodoFin] == -1 && nodoFin != nodoInicio) { //no existe camino
        return camino;
    }
    
    int nodoActual = nodoFin;
    while (nodoActual != -1) { //retrocede desde fin hasta inicio
        camino.push_back(nodoActual);
        nodoActual = predecesores[nodoActual]; //sigue al predecesor
    }
    
    reverse(camino.begin(), camino.end()); //invierte para tener orden correcto
    return camino;
}

//FUNCION que guarda resultados y métricas en archivo de texto
void escribirResultado(const string& nombreArchivo, const vector<int>& camino, 
                       int distanciaTotal, const MetricasRendimiento& m) {
    ofstream archivo(nombreArchivo); //crea archivo de salida
    
    if (!archivo.is_open()) {
        cerr << "Error: No se pudo crear el archivo de salida" << endl;
        return;
    }
    
    archivo << "Distancia total: ";
    if (distanciaTotal == INT_MAX) {
        archivo << "INFINITO (no existe camino)" << endl;
    } else {
        archivo << distanciaTotal << endl;
    }
    
    archivo << "Camino: ";
    if (camino.empty()) {
        archivo << "No existe camino" << endl;
    } else {
        for (size_t i = 0; i < camino.size(); i++) {
            archivo << camino[i];
            if (i < camino.size() - 1) archivo << " -> ";
        }
        archivo << endl;
    }
    
    archivo << "\n=== METRICAS DE RENDIMIENTO ===" << endl;
    archivo << "Tiempo de ejecucion: " << fixed << setprecision(6) << m.tiempoEjecucion << " segundos" << endl;
    archivo << "Tiempo (ms): " << fixed << setprecision(3) << m.tiempoEjecucion * 1000 << " milisegundos" << endl;
    archivo << "Memoria maxima (RSS): " << fixed << setprecision(2) << m.memoriaMB << " MB" << endl;
    archivo << "Memoria (KB): " << m.memoriaMaximaKB << " KB" << endl;
    archivo << "Procesos utilizados: " << m.numProcesos << endl;
    archivo << "Nodos del grafo: " << m.numNodos << endl;
    archivo << "Aristas del grafo: " << m.numAristas << endl;
    archivo << "\n=== METRICAS DE SISTEMA ===" << endl;
    archivo << "Faltas de pagina menores: " << m.faltasPaginaMenores << endl;
    archivo << "Faltas de pagina mayores: " << m.faltasPaginaMayores << endl;
    archivo << "Cambios de contexto voluntarios: " << m.cambiosContextoVol << endl;
    archivo << "Cambios de contexto involuntarios: " << m.cambiosContextoInvol << endl;
    
    if (m.numProcesos > 1 && m.tiempoSecuencial > 0) { //si hay métricas de paralelismo
        archivo << "\n=== METRICAS DE PARALELISMO ===" << endl;
        archivo << "Tiempo secuencial: " << fixed << setprecision(6) << m.tiempoSecuencial << " segundos" << endl;
        archivo << "Speedup: " << fixed << setprecision(4) << m.speedup << "x" << endl;
        archivo << "Eficiencia: " << fixed << setprecision(2) << m.eficiencia * 100 << " %" << endl;
    }
    
    archivo.close();
}


int main(int argc, char* argv[]) {
    if (argc < 2) { //verifica argumentos
        cerr << "Uso: " << argv[0] << " <archivo_entrada> [num_procesos]" << endl;
        return 1;
    }
    
    string nombreArchivo = argv[1];
    int numProcesosSistema = sysconf(_SC_NPROCESSORS_ONLN); //detecta núcleos del CPU
    int numProcesos = (argc >= 3) ? atoi(argv[2]) : numProcesosSistema; //usa arg o detecta auto
    
    if (numProcesos <= 0) numProcesos = 1; //mínimo 1 proceso
    
    int numNodos, nodoInicio, nodoFin;
    vector<Arista> aristas;
    
    cout << "\n╔════════════════════════════════════════════════════════════╗" << endl;
    cout << "║     BELLMAN-FORD PARALELO (C++ FORK/PIPES)                 ║" << endl;
    cout << "╚════════════════════════════════════════════════════════════╝" << endl;
    
    cout << "\nLeyendo grafo desde " << nombreArchivo << "..." << endl;
    
    if (!leerGrafo(nombreArchivo, numNodos, nodoInicio, nodoFin, aristas)) {
        return 1;
    }
    
    cout << "Grafo cargado: " << numNodos << " nodos, " << aristas.size() 
         << " aristas, ruta " << nodoInicio << " -> " << nodoFin << endl;
    cout << "Usando " << numProcesos << " procesos" << endl;
    
    struct rusage usoInicial = obtenerMetricasRecursos(); //captura métricas iniciales
    long memoriaInicial = obtenerUsoMemoria();
    
    cout << "\nEjecutando algoritmo..." << endl;
    
    struct timeval tiempoInicio, tiempoFin;
    gettimeofday(&tiempoInicio, NULL); //marca tiempo inicial
    
    Resultado resultado = bellmanFordParalelo(numNodos, nodoInicio, aristas, numProcesos); //ejecuta algoritmo
    
    gettimeofday(&tiempoFin, NULL); //marca tiempo final
    
    double tiempoEjecucion = (tiempoFin.tv_sec - tiempoInicio.tv_sec) + 
                            (tiempoFin.tv_usec - tiempoInicio.tv_usec) / 1000000.0; //calcula tiempo en segundos
    
    struct rusage usoFinal = obtenerMetricasRecursos(); //captura métricas finales
    long memoriaFinal = obtenerUsoMemoria();
    
    vector<int> camino = reconstruirCamino(resultado.predecesores, nodoInicio, nodoFin); //obtiene camino
    int distanciaTotal = resultado.distancias[nodoFin]; //obtiene distancia final
    
    MetricasRendimiento metricas;
    metricas.tiempoEjecucion = tiempoEjecucion;
    metricas.memoriaMaximaKB = (memoriaFinal > memoriaInicial) ? memoriaFinal : memoriaInicial;
    metricas.memoriaMB = metricas.memoriaMaximaKB / 1024.0; //convierte a MB
    metricas.faltasPaginaMenores = usoFinal.ru_minflt - usoInicial.ru_minflt; //calcula diferencia
    metricas.faltasPaginaMayores = usoFinal.ru_majflt - usoInicial.ru_majflt;
    metricas.cambiosContextoVol = usoFinal.ru_nvcsw - usoInicial.ru_nvcsw;
    metricas.cambiosContextoInvol = usoFinal.ru_nivcsw - usoInicial.ru_nivcsw;
    metricas.numProcesos = numProcesos;
    metricas.numNodos = numNodos;
    metricas.numAristas = aristas.size();
    
    if (numProcesos > 1) { //si es ejecución paralela
        metricas.tiempoSecuencial = 0.0; //requiere ejecución previa con 1 proceso
        metricas.speedup = 0.0;
        metricas.eficiencia = 0.0;
    } else { //ejecución secuencial
        metricas.tiempoSecuencial = tiempoEjecucion;
        metricas.speedup = 1.0;
        metricas.eficiencia = 1.0;
    }
    
    cout << "\n═══ RESULTADO ═══" << endl;
    cout << "Distancia: ";
    if (distanciaTotal == INT_MAX) {
        cout << "INFINITO" << endl;
    } else {
        cout << distanciaTotal << endl;
    }
    
    cout << "Camino: ";
    if (camino.empty()) {
        cout << "No existe" << endl;
    } else {
        for (size_t i = 0; i < camino.size(); i++) {
            cout << camino[i];
            if (i < camino.size() - 1) cout << " -> ";
        }
        cout << endl;
    }
    
    escribirResultado("salidaFork.txt", camino, distanciaTotal, metricas); //guarda en archivo
    mostrarEstadisticas(metricas); //muestra estadísticas
    
    cout << "\nResultados guardados en salidaFork.txt" << endl;
    
    return 0;
}