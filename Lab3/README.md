# Laboratorio 3: Sistemas Operativos
## Algoritmo de Bellman-Ford Paralelizado

---

**Autores:**
- Integrante 1: Miguel Cornejo - [21.372.437-1]
- Integrante 2: Diego Lobos - [21.799.105-6]

**Profesor:** Viktor Tapia  
**Ayudante:** Luciano Yevenes  
**Fecha de Entrega:** 9 de Noviembre de 2025

---

##  Descripción del Laboratorio

Este laboratiorio implementa el **algoritmo de Bellman-Ford** para encontrar el camino más corto en un grafo ponderado dirigido, utilizando dos paradigmas diferentes de paralelización:

### Implementación C++ (Fork y Pipes)
- **Paradigma:** Multiproceso usando `fork()` y comunicación mediante `pipes`
- **Archivo:** `Lab3_Lobos_Cornejo.cpp`
- **Salida:** `salidaFork.txt`

### Implementación Java (Threads)
- **Paradigma:** Multithreading con threads nativos de Java
- **Sincronización:** `CountDownLatch` y `AtomicIntegerArray`
- **Archivo:** `Lab3_Lobos_Cornejo.java`
- **Salida:** `salidaThread.txt`

### Objetivo
Comparar el rendimiento de ambos paradigmas en términos de:
- Tiempo de ejecución
- Uso de memoria
- Métricas del sistema (faltas de página, cambios de contexto)
- Escalabilidad

---

## Estructura del Laboratorio

```
Lab3_Lobos_Cornejo/
├── Lab3_Lobos_Cornejo.cpp      # Implementación C++ (Fork)
├── Lab3_Lobos_Cornejo.java     # Implementación Java (Threads)
├── Makefile                     # Automatización de compilación
├── README.md                    # Este archivo
├── informe_lab3.md     # Informe técnico completo
│
├── Archivos de Prueba:
├── grafo_prueba.txt             # Grafo defecto
├── test1_facil.txt             # Grafo fácil (10 nodos)
├── test2_medio.txt             # Grafo medio (50 nodos)
├── test3_dificil.txt           # Grafo difícil (100 nodos)
│
├── Archivos de Salida:
├── salidaFork.txt              # Resultados C++ Fork
└── salidaThread.txt            # Resultados Java Thread
```

---

## Algoritmo Implementado

### Bellman-Ford

**Descripción:**  
Encuentra el camino más corto desde un nodo origen a todos los demás nodos en un grafo ponderado dirigido. Puede manejar pesos negativos.

**Complejidad:**
- Temporal: **O(V × E)** donde V = nodos, E = aristas
- Espacial: **O(V)**

**Paralelización:**
- **C++:** Las aristas se dividen entre procesos hijos que comunican actualizaciones al padre vía pipes
- **Java:** Cada thread procesa un subconjunto de aristas con acceso directo a memoria compartida

---

## Requisitos del Sistema

### Software Necesario

**Para C++:**
```bash
# Verificar compilador
g++ --version
# Requiere: g++ 11.0 o superior con soporte C++11
```

**Para Java:**
```bash
# Verificar Java
java -version
javac -version
# Requiere: JDK 8 o superior
```

**Sistema Operativo:**
- Linux/Unix (para versión C++ con fork)
- Windows puede usar WSL o máquina virtual Linux

---

## Compilación y Ejecución

### Opción 1: Usando Makefile (RECOMENDADO)

```bash
# Compilar ambas versiones
make all

# Compilar solo C++
make cpp

# Compilar solo Java
make java

# Limpiar archivos generados
make clean
```

### Opción 2: Compilación Manual

```bash
# C++
g++ -std=c++11 -Wall -Wextra -O2 -o L Lab3_Lobos_Cornejo.cpp

# Java
javac Lab3_Lobos_Cornejo.java
```

### Ejecución

```bash
# C++ - Detección automática de procesadores
./Lab3_Lobos_Cornejo <archivo_grafo.txt>

# Java - Detección automática de procesadores
java Lab3_Lobos_Cornejo <archivo_grafo.txt>

# Especificar número de workers manualmente (opcional)
./Lab3_Lobos_Cornejo <archivo_grafo.txt> <num_procesos>
java Lab3_Lobos_Cornejo <archivo_grafo.txt> <num_threads>
```

### Ejemplos de Uso

```bash
# Prueba Fácil (10 nodos)
./Lab3_Lobos_Cornejo test1_facil.txt
java Lab3_Lobos_Cornejo test1_facil.txt

# Prueba Media (50 nodos)
./Lab3_Lobos_Cornejo test2_medio.txt
java Lab3_Lobos_Cornejo test2_medio.txt

# Prueba Difícil (100 nodos)
./Lab3_Lobos_Cornejo test3_dificil.txt
java Lab3_Lobos_Cornejo test3_dificil.txt
```

---

## Formato del Archivo de Entrada

```
<número_de_nodos>
<nodo_inicio>
<nodo_fin>
<origen> <destino> <peso>
<origen> <destino> <peso>
...
```

**Ejemplo (`test1_facil.txt`):**
```
10
0
9
0 1 4
0 7 8
1 2 8
1 7 11
2 3 7
...
```

**Interpretación:**
- 10 nodos (numerados del 0 al 9)
- Nodo inicial: 0
- Nodo destino: 9
- Arista del nodo 0 al 1 con peso 4
- Arista del nodo 0 al 7 con peso 8
- etc.

---

## Archivos de Salida

### salidaFork.txt (C++ Fork)

```
Distancia total: 19
Camino: 0 -> 1 -> 2 -> 8 -> 9

=== METRICAS DE RENDIMIENTO ===
Tiempo de ejecucion: 0.034267 segundos
Tiempo (ms): 34.267 milisegundos
Memoria maxima (RSS): 3.61 MB
Memoria (KB): 3696 KB
Procesos utilizados: 6
Nodos del grafo: 10
Aristas del grafo: 15

=== METRICAS DE SISTEMA ===
Faltas de pagina menores: 147
Faltas de pagina mayores: 0
Cambios de contexto voluntarios: 15
Cambios de contexto involuntarios: 5
```

### salidaThread.txt (Java Thread)

```
Distancia total: 19
Camino: 0 -> 1 -> 2 -> 8 -> 9

=== METRICAS DE RENDIMIENTO ===
Tiempo de ejecucion: 0.007765 segundos
Tiempo (ms): 7.765 milisegundos
Memoria usada: 1 MB
Memoria maxima JVM: 1986 MB
Threads utilizados: 6
Procesadores disponibles: 6
Nodos del grafo: 10
Aristas del grafo: 15

=== EFICIENCIA ===
Tiempo por nodo: 7.76e-04 segundos
Tiempo por arista: 5.18e-04 segundos
Memoria por nodo: 0.1000 MB
```

---

## Resultados Experimentales (Resumen)

### Comparación de Rendimiento

| Prueba | Nodos | C++ Fork | Java Thread | Factor |
|--------|-------|----------|-------------|--------|
| Fácil  | 10    | 34.27 ms | 7.77 ms     | 4.41x  |
| Media  | 50    | 122.56 ms| 10.47 ms    | 11.71x |
| Difícil| 100   | 198.16 ms| 32.24 ms    | 6.15x  |

**Promedio:** Java es **7.42x más rápido** que C++ Fork

### Comparación de Memoria

| Prueba | C++ Fork | Java Thread | Diferencia |
|--------|----------|-------------|------------|
| Fácil  | 3.61 MB  | 1.00 MB     | 72.3% menos|
| Media  | 3.55 MB  | 1.00 MB     | 71.8% menos|
| Difícil| 3.51 MB  | 1.00 MB     | 71.5% menos|

**Promedio:** Java usa **3.56x menos memoria** que C++ Fork

### Conclusiones Principales

 **Java Thread es consistentemente más rápido** (4.41x - 11.71x)  
 **Java Thread usa menos memoria** (~72% menos)  
 **Ambas implementaciones son correctas** (mismos resultados)  
 **Java escala mejor** con diferentes números de workers  
 **C++ sufre más overhead** de gestión de procesos

---

## Características Técnicas

### Métricas Recolectadas

#### C++ (Fork y Pipes)
- Tiempo de ejecución (microsegundos)
- Memoria RSS (Resident Set Size)
- Faltas de página (menores y mayores)
- Cambios de contexto (voluntarios e involuntarios)
- Número de procesos utilizados

#### Java (Threads)
- Tiempo de ejecución (nanosegundos)
- Memoria usada y máxima JVM
- Número de procesadores disponibles
- Número de threads utilizados
- Métricas de eficiencia (tiempo/nodo, memoria/nodo)

### Librerías Utilizadas

**C++ (Solo estándar):**
```cpp
#include <iostream>        // I/O
#include <fstream>         // Archivos
#include <vector>          // Contenedores
#include <algorithm>       // Algoritmos
#include <unistd.h>        // fork, pipe
#include <sys/wait.h>      // waitpid
#include <sys/time.h>      // gettimeofday
#include <sys/resource.h>  // getrusage
```

**Java (Solo estándar):**
```java
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicIntegerArray;
```

---

## Supuestos

### Sobre el Grafo
- El archivo cumple con el formato especificado
- Los nodos están numerados consecutivamente desde 0
- Se permiten pesos negativos
- El grafo puede tener ciclos
- El nodo inicial y final son válidos

### Sobre el Sistema
- Hay suficiente memoria RAM para el grafo completo
- El sistema permite crear los procesos/threads solicitados
- Sistema operativo Linux/Unix para la versión C++
- Acceso a `/proc/self/status` para mediciones

### Sobre la Ejecución
- Si no se especifica workers, se detectan automáticamente
- El número óptimo depende del hardware disponible
- Más workers no siempre significa mejor rendimiento

---

## Solución de Problemas

### Error: "fork: Cannot allocate memory"
```bash
# Reducir número de workers
./Lab3_Lobos_Cornejo grafo.txt 2
```

### Error: "Error al crear pipe"
```bash
# Aumentar límite de descriptores
ulimit -n 4096
./Lab3_Lobos_Cornejo grafo.txt 4
```

### Error: "java.lang.OutOfMemoryError"
```bash
# Aumentar memoria heap de Java
java -Xmx4g Lab3_Lobos_Cornejo grafo.txt 4
```

### Los programas no se ejecutan en Windows
- Usar WSL (Windows Subsystem for Linux)
- Usar una máquina virtual con Linux
- La versión C++ con fork NO funciona nativamente en Windows

---

## Comandos Útiles del Makefile

```bash
# Compilación
make all              # Compila ambas versiones
make cpp              # Solo C++
make java             # Solo Java

# Pruebas
make test             # Ejecuta ambas y compara resultados (con grafo_prueba.txt)
make ejemplo          # Crea grafo de ejemplo

# Limpieza
make clean            # Limpia ejecutables y salidas
make help             # Muestra ayuda
```

---

## Ejecución Rápida (5 minutos)

```bash
# 1. Compilar
make all

# 2. Ejecutar pruebas
./Lab3_Lobos_Cornejo test1_facil.txt
java Lab3_Lobos_Cornejo test1_facil.txt

./Lab3_Lobos_Cornejo test2_medio.txt
java Lab3_Lobos_Cornejo test2_medio.txt

./Lab3_Lobos_Cornejo test3_dificil.txt
java Lab3_Lobos_Cornejo test3_dificil.txt

# 3. Ver resultados
cat salidaFork.txt
cat salidaThread.txt
```

---

## Notas Importantes

1. **Detección Automática:** Si no especificas workers, se detectan automáticamente según el número de procesadores disponibles.

2. **Resultados Consistentes:** Ambas implementaciones siempre encuentran el mismo camino y distancia (si no, hay un bug).

3. **Rendimiento Variable:** Los tiempos pueden variar según:
   - Hardware disponible
   - Carga del sistema
   - Número de workers configurados
   - Tamaño y topología del grafo

4. **Modo Secuencial:** Con grafos pequeños, las implementaciones pueden ejecutarse en "modo secuencial" a pesar de configurar múltiples workers, ya que el overhead de paralelización excede los beneficios.

---

## Hallazgos importantes

### ¿Cuál es más rápido?
**Java Thread** - Entre 4.41x y 11.71x más rápido que C++ Fork

### ¿Cuál usa menos memoria?
**Java Thread** - Aproximadamente 3.56x menos memoria

### ¿Cuál es más escalable?
**Java Thread** - Degrada solo 1.43x con menos workers vs 2.24x de C++ Fork

### ¿Cuándo usar cada uno?

**Usar Java Thread cuando:**
- Rendimiento es prioritario
- Hay compartición intensiva de datos
- Recursos de memoria son limitados
- Se necesita código simple y mantenible

**Usar C++ Fork cuando:**
- Se requiere aislamiento total entre procesos
- Seguridad es más importante que rendimiento
- Se trabaja con código legacy no thread-safe
- Se planea escalar a sistemas distribuidos