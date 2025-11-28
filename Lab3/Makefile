# Compiladores y flags
CXX = g++
CXXFLAGS = -std=c++11 -Wall -Wextra -O2
JAVAC = javac
JAVA = java

# Nombres de archivos
CPP_SOURCE = Lab3_Lobos_Cornejo.cpp
JAVA_SOURCE = Lab3_Lobos_Cornejo.java
CPP_EXEC = Lab3_Lobos_Cornejo
JAVA_CLASS = Lab3_Lobos_Cornejo

# Archivos de salida
OUTPUT_CPP = salidaFork.txt
OUTPUT_JAVA = salidaThread.txt

# Archivo de entrada por defecto
INPUT_FILE = grafo_prueba.txt

# Colores para output
RED = \033[0;31m
GREEN = \033[0;32m
YELLOW = \033[1;33m
BLUE = \033[0;34m
NC = \033[0m

################################################################################
# REGLA PRINCIPAL
################################################################################

.PHONY: all
all: cpp java
	@echo ""
	@echo "$(GREEN)════════════════════════════════════════════════════════════$(NC)"
	@echo "$(GREEN)  ✓ Compilación completada exitosamente$(NC)"
	@echo "$(GREEN)════════════════════════════════════════════════════════════$(NC)"
	@echo ""
	@echo "Ejecutables generados:"
	@echo "  • C++ (Fork):    ./$(CPP_EXEC) <archivo.txt> [num_procesos]"
	@echo "  • Java (Thread): java $(JAVA_CLASS) <archivo.txt> [num_threads]"
	@echo ""

################################################################################
# COMPILACIÓN
################################################################################

.PHONY: cpp
cpp: $(CPP_SOURCE)
	@echo "$(BLUE)Compilando C++ (Fork y Pipes)...$(NC)"
	$(CXX) $(CXXFLAGS) -o $(CPP_EXEC) $(CPP_SOURCE)
	@echo "$(GREEN)✓ Compilación C++ exitosa$(NC)"

.PHONY: java
java: $(JAVA_SOURCE)
	@echo "$(BLUE)Compilando Java (Threads)...$(NC)"
	$(JAVAC) $(JAVA_SOURCE)
	@echo "$(GREEN)✓ Compilación Java exitosa$(NC)"

################################################################################
# EJECUCIÓN
################################################################################

.PHONY: run-cpp
run-cpp: cpp
	@echo ""
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	@echo "$(BLUE)  Ejecutando C++ (Forks)$(NC)"
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	./$(CPP_EXEC) $(INPUT_FILE)

.PHONY: run-java
run-java: java
	@echo ""
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	@echo "$(BLUE)  Ejecutando Java (Threads)$(NC)"
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	$(JAVA) $(JAVA_CLASS) $(INPUT_FILE)

.PHONY: run
run: run-cpp run-java
	@echo ""
	@echo "$(GREEN)✓ Ambas versiones ejecutadas$(NC)"

################################################################################
# PRUEBAS
################################################################################

.PHONY: test
test: all
	@echo ""
	@echo "$(YELLOW)═══════════════════════════════════════════════════════════$(NC)"
	@echo "$(YELLOW)  PRUEBA COMPARATIVA$(NC)"
	@echo "$(YELLOW)═══════════════════════════════════════════════════════════$(NC)"
	@echo ""
	@echo "$(BLUE)>>> Ejecutando C++ (Forks)...$(NC)"
	@./$(CPP_EXEC) $(INPUT_FILE)
	@echo ""
	@echo "$(BLUE)>>> Ejecutando Java (Threads)...$(NC)"
	@$(JAVA) $(JAVA_CLASS) $(INPUT_FILE)
	@echo ""
	@echo "$(YELLOW)═══════════════════════════════════════════════════════════$(NC)"
	@echo "$(YELLOW)  COMPARACIÓN DE RESULTADOS$(NC)"
	@echo "$(YELLOW)═══════════════════════════════════════════════════════════$(NC)"
	@echo ""
	@echo "$(GREEN)C++ Fork (salidaFork.txt):$(NC)"
	@head -n 2 $(OUTPUT_CPP) 2>/dev/null || echo "Archivo no encontrado"
	@echo ""
	@echo "$(GREEN)Java Thread (salidaThread.txt):$(NC)"
	@head -n 2 $(OUTPUT_JAVA) 2>/dev/null || echo "Archivo no encontrado"
	@echo ""



################################################################################
# GENERACIÓN DE GRAFOS
################################################################################

.PHONY: ejemplo
ejemplo:
	@echo "$(BLUE)Creando archivo de ejemplo: $(INPUT_FILE)$(NC)"
	@echo "5" > $(INPUT_FILE)
	@echo "0" >> $(INPUT_FILE)
	@echo "4" >> $(INPUT_FILE)
	@echo "0 1 6" >> $(INPUT_FILE)
	@echo "0 3 7" >> $(INPUT_FILE)
	@echo "1 2 5" >> $(INPUT_FILE)
	@echo "1 3 8" >> $(INPUT_FILE)
	@echo "1 4 -4" >> $(INPUT_FILE)
	@echo "2 1 -2" >> $(INPUT_FILE)
	@echo "3 2 -3" >> $(INPUT_FILE)
	@echo "3 4 9" >> $(INPUT_FILE)
	@echo "4 0 2" >> $(INPUT_FILE)
	@echo "4 2 7" >> $(INPUT_FILE)
	@echo "$(GREEN)✓ Archivo de ejemplo creado$(NC)"

################################################################################
# LIMPIEZA
################################################################################

.PHONY: clean
clean:
	@echo "$(BLUE)Limpiando archivos generados...$(NC)"
	@rm -f $(CPP_EXEC)
	@rm -f *.class
	@rm -f $(OUTPUT_CPP) $(OUTPUT_JAVA)
	@echo "$(GREEN)✓ Limpieza completada$(NC)"

.PHONY: clean-all
clean-all: clean
	@echo "$(BLUE)Limpiando también grafos y resultados...$(NC)"
	@rm -rf grafos_experimentos
	@rm -rf resultados_experimentos
	@rm -f generar_grafo
	@rm -f *.txt
	@echo "$(GREEN)✓ Limpieza completa$(NC)"

################################################################################
# AYUDA
################################################################################

.PHONY: help
help:
	@echo ""
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	@echo "$(BLUE)  MAKEFILE - LABORATORIO 3: SISTEMAS OPERATIVOS$(NC)"
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	@echo ""
	@echo "$(YELLOW)Comandos de compilación:$(NC)"
	@echo "  make all              - Compila ambas versiones"
	@echo "  make cpp              - Compila solo C++"
	@echo "  make java             - Compila solo Java"
	@echo ""
	@echo "$(YELLOW)Comandos de ejecución:$(NC)"
	@echo "  make run-cpp          - Ejecuta versión C++"
	@echo "  make run-java         - Ejecuta versión Java"
	@echo "  make run              - Ejecuta ambas versiones"
	@echo "  make test             - Ejecuta y compara resultados de geafo_prueba.txt"
	@echo ""
	@echo "$(YELLOW)Comandos de utilidad:$(NC)"
	@echo "  make ejemplo          - Crea grafo de ejemplo"
	@echo "  make clean            - Limpia ejecutables y salidas"
	@echo "  make clean-all        - Limpieza completa (incluye grafos)"
	@echo "  make help             - Muestra esta ayuda"
	@echo ""
	@echo "$(YELLOW)Ejemplos:$(NC)"
	@echo "  make all && make run                    - Compilar y ejecutar ambos programas"
	@echo "  make run-cpp INPUT_FILE=mi_grafo.txt    - Ejecutar C++ con archivo específico"
	@echo ""
	@echo "$(BLUE)═══════════════════════════════════════════════════════════$(NC)"
	@echo ""

################################################################################
# Variables de configuración
################################################################################

.DEFAULT_GOAL := all