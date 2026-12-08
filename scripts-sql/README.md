# Guía de ejecución de scripts SQL — CineFlix

Sigue estos pasos en **SQL Server Management Studio (SSMS)** o **Azure Data Studio** para inicializar la base de datos:

## Paso 1: Crear la base de datos y tablas base
1. Abre el archivo `CINEFIXINIT.sql`.
2. Ejecuta el script completo para crear la base de datos `CineFlix` y sus tablas principales.

## Paso 2: Crear procedimientos almacenados, triggers e índices
1. Abre el archivo `CineFlixDEV.sql`.
2. Asegúrate de seleccionar la base de datos al inicio:
   ```sql
   USE CineFlix;
   GO
   ```
3. Ejecuta las secciones en el siguiente orden de dependencias:
   1. **Cambios de tablas y columnas**:
      - `ALTER TABLE Sala` (línea 124)
      - `ALTER TABLE Asiento` (líneas 216 y 275)
      - `CREATE TABLE ReservaTemporal` (línea 465)
      - `CREATE TABLE LogCancelaciones` (línea 636)
   2. **Procedimientos almacenados** *(ejecuta cada `CREATE OR ALTER PROCEDURE` en su propio lote, separado por `GO`)*:
      - `ObtenerPeliculasProximas`, `ObtenerPeliculasEnEstreno`, `ObtenerPeliculasNoEstrenoNiProximas`, `ObtenerPeliculaPorId`
      - `ObtenerAsientosOcupados` (versión de la línea 95)
      - `ObtenerAsientosOcupadosPorFuncion` (línea 108)
      - `ObtenerAsientosPorSala` (línea 132)
      - `registrar_boletos` (línea 364)
      - `ocupar_asientos_funcion` (línea 402)
      - `bloquear_asientos_temporalmente` (línea 475)
      - `liberar_reservas_expiradas` (línea 502)
      - `liberar_reserva_usuario` (línea 523)
      - `reporte_ventas_por_pelicula_y_fecha` (línea 552)
      - `registrar_pago` (versión de la línea 743)
      - `obtener_asientos_temporalmente_bloqueados` (línea 785)
   3. **Triggers**:
      - `trg_auditoria_boleto` (línea 595)
      - `trg_log_cancelacion_reserva` (línea 644)
   4. **Índices**:
      - `CREATE INDEX` / `CREATE UNIQUE INDEX` (líneas 697–703)
   5. **Roles y usuarios** *(opcional)*:
      - `CREATE ROLE` / `CREATE USER` / `ALTER ROLE` (líneas 665–674)
   6. **Datos de prueba (`INSERT` / `EXEC`)** *(opcional, al final)*:
      - `INSERT INTO Funcion ...` (línea 809) y las llamadas `EXEC` de prueba.
