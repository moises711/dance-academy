package academia.ui.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Models {

    // --- Alumno ---
    public record Alumno(
        String codigo,
        String dni,
        String nombres,
        String apellidos,
        String telefono,
        String correo,
        LocalDate fechaNacimiento,
        String estado
    ) {
        public String getNombreCompleto() {
            return nombres + " " + apellidos;
        }
        /** Alias de getNombreCompleto() para compatibilidad con vistas que usan .nombreCompleto() */
        public String nombreCompleto() {
            return nombres + " " + apellidos;
        }
    }

    // --- Matrícula ---
    public record Matricula(
        String codigo,
        String alumnoNombre,
        String alumnoDni,
        String tipoPlan,
        String planDetalle,
        List<String> disciplinas,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        BigDecimal precioTotal,
        BigDecimal saldoPendiente,
        String estado,
        String instructorAsignado
    ) {
        public Matricula(
            String codigo,
            String alumnoNombre,
            String alumnoDni,
            String tipoPlan,
            String planDetalle,
            List<String> disciplinas,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            BigDecimal precioTotal,
            BigDecimal saldoPendiente,
            String estado
        ) {
            this(codigo, alumnoNombre, alumnoDni, tipoPlan, planDetalle, disciplinas, fechaInicio, fechaFin, precioTotal, saldoPendiente, estado, null);
        }

        /** Alias de planDetalle para compatibilidad con vistas que usan .plan() */
        public String plan() { return planDetalle; }

        /** Instructor asignado (explícito o Sin asignar si no está definido) */
        public String instructor() {
            if (instructorAsignado != null && !instructorAsignado.isBlank()) {
                return instructorAsignado;
            }
            return "Sin asignar";
        }

        /** Iniciales del instructor para avatar */
        public String instructorIniciales() {
            String inst = instructor();
            if ("Sin asignar".equals(inst)) return "??";
            String[] partes = inst.split(" ");
            if (partes.length >= 2) {
                return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
            }
            return inst.substring(0, 2).toUpperCase();
        }
    }

    // --- Pago ---
    public record Pago(
        String codigo,
        String alumnoNombre,
        String concepto,
        String metodo,      // Yape, Efectivo
        String numeroBoleta,
        BigDecimal monto,
        String estado,       // Pagado, Pendiente, Vencido
        LocalDate fecha
    ) {
        public String boleta() { return numeroBoleta; }
    }

    // --- Instructor ---
    public record Instructor(
        String nombre,
        String iniciales,
        List<String> disciplinas,
        String telefono,
        BigDecimal tarifaHora,
        String estado
    ) {}

    public record Sala(String nombre, String descripcion) {
        public String etiqueta() { return descripcion == null || descripcion.isBlank() ? nombre : nombre + " (" + descripcion + ")"; }
    }

    // --- Clase Programada ---
    public record ClaseProgramada(
        String id,
        String disciplina,
        String instructor,
        List<String> dias,
        String horaInicio,
        String horaFin,
        int cupoMaximo,
        int cupoOcupado,
        String sala
    ) {
        public ClaseProgramada {
            if (sala == null || sala.isBlank()) sala = "Sala Principal";
        }
        public ClaseProgramada(String id, String disciplina, String instructor, List<String> dias,
                               String horaInicio, String horaFin, int cupoMaximo, int cupoOcupado) {
            this(id, disciplina, instructor, dias, horaInicio, horaFin, cupoMaximo, cupoOcupado, "Sala Principal");
        }
    }

    // --- Control de Peso ---
    public record ControlPeso(
        LocalDate fecha,
        BigDecimal pesoKg
    ) {}

    // --- Historial de Asistencia (por alumno, en ficha) ---
    public record AsistenciaHistorial(
        LocalDate fecha,
        String disciplina,  // clase / disciplina
        String estado       // Asistió, Faltó
    ) {}

    // --- Asistencia de Alumno (vista Asistencias) ---
    public record AsistenciaAlumno(
        String codigo,
        String alumnoNombre,
        String estado,       // "Asistió (HH:mm)", "Sin registrar", "Sin marcar"
        String horaEntrada
    ) {}

    // --- Asistencia de Instructor (vista Asistencias tab Instructores) ---
    public record AsistenciaInstructor(
        String instructor,
        String clase,
        String horaProgramada,
        String horaEntradaReal,
        int retrasoMinutos
    ) {}

    // --- Detalle de Liquidación ---
    public record DetalleLiquidacion(
        LocalDate fecha,
        String horaProgramada,
        String horaEntrada,
        int retrasoMinutos,
        boolean descuentoAplicado,
        BigDecimal subtotal
    ) {}

    // --- Participante de Sorteo ---
    public record ParticipanteSorteo(
        String codigo,
        String alumnoNombre,
        int mesesAntiguedad,
        boolean elegible
    ) {
        public int meses() { return mesesAntiguedad; }
    }

    // --- Historial de Sorteo ---
    public record HistorialSorteo(
        LocalDate fecha,
        String ganador,
        String premioEntregado,
        String estado // Pendiente entrega, Aplicado, Entregado
    ) {}

    // --- Egreso ---
    public record Egreso(
        LocalDate fecha,
        String instructor,
        BigDecimal monto,
        String metodo // Yape, Efectivo
    ) {}

    // --- Fila de Reporte ---
    public record FilaReporte(
        LocalDate fecha,
        String numeroBoleta,
        String alumno,
        String disciplina,
        String metodo,
        BigDecimal monto
    ) {}

    // --- Resultado de consulta DNI ---
    public record ResultadoDni(
        String dni,
        String nombres,
        String apellidos
    ) {
        /** Siempre devuelve true (demo); en producción indicaría si el DNI fue hallado. */
        public boolean encontrado() { return nombres != null && !nombres.isEmpty(); }
    }

    // --- Resultado de consulta RUC ---
    public record ResultadoRuc(
        String ruc,
        String razonSocial,
        String direccion
    ) {
        /** Siempre devuelve true (demo); en producción indicaría si el RUC fue hallado. */
        public boolean encontrado() { return razonSocial != null && !razonSocial.isEmpty(); }
    }

    // --- Horario del Alumno (Asignación en Ficha Alumno) ---
    public record HorarioAlumnoItem(
        String id,
        /** Identificador de la clase a la que queda asignado el alumno. Antes
         *  no existia y la asignacion era una copia del texto de la clase: no
         *  se podia contar cuantos alumnos tenia una clase ni enterarse de que
         *  la clase habia cambiado de hora. */
        String claseId,
        String plan,
        String disciplina,
        String horario,
        String dias,
        String sala,
        String instructor,
        String estado
    ) {}

    // --- Datos de la academia (tabla academia, una sola fila) ---
    public record Academia(
        String nombre,
        String ruc,
        String direccion,
        String telefono,
        String email,
        String moneda
    ) {}
}
