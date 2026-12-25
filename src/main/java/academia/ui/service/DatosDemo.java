package academia.ui.service;

import academia.ui.model.Models.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class DatosDemo implements
        AlumnoService,
        MatriculaService,
        PagoService,
        InstructorService,
        ClaseService,
        AsistenciaService,
        SorteoService,
        FinanzasService,
        ReporteService,
        ConsultaDocumentoService {

    private static class Instancia { private static final DatosDemo INSTANCE = new DatosDemo(); }
    public static DatosDemo getInstance() { return Instancia.INSTANCE; }
    public static DatosDemo getInstancia() { return Instancia.INSTANCE; }

    private final ObservableList<Alumno> alumnos = FXCollections.observableArrayList();
    private final ObservableList<Matricula> matriculas = FXCollections.observableArrayList();
    private final ObservableList<Pago> pagos = FXCollections.observableArrayList();
    private final ObservableList<Instructor> instructores = FXCollections.observableArrayList();
    private final Map<Instructor, String> dniInstructores = new IdentityHashMap<>();
    private final ObservableList<ClaseProgramada> clases = FXCollections.observableArrayList();
    private final ObservableList<Sala> salas = FXCollections.observableArrayList();
    private final ObservableList<HistorialSorteo> historialSorteos = FXCollections.observableArrayList();
    private final ObservableList<Egreso> egresos = FXCollections.observableArrayList();
    private final ObservableList<String> disciplinasCatalogo = FXCollections.observableArrayList();

    private final Map<String, ObservableList<ControlPeso>> pesosPorAlumno = new HashMap<>();
    private final Map<String, ObservableList<AsistenciaHistorial>> asistenciasPorAlumno = new HashMap<>();
    private final Map<String, ObservableList<HorarioAlumnoItem>> horariosPorAlumno = new HashMap<>();
    private final Map<String, ObservableList<DetalleLiquidacion>> liquidacionesPorInstructor = new HashMap<>();

    private DatabaseSync db = new DatabaseSync();
    private final ObservableList<Matricula> historialMatriculas = FXCollections.observableArrayList();
    private int siguienteBoletaSeq;
    record Disciplina(String nombre) {}
    record SalaEliminada(String nombre) {}

    public DatosDemo() {
        alumnos.setAll(db.alumnos());
        recargarMatriculas();
        pagos.setAll(db.pagos());
        List<ClaseProgramada> enSuTabla = db.clases();
        if (enSuTabla.isEmpty()) {
            // Conversion de una sola vez: las clases que estaban guardadas como
            // bloque de texto pasan a su tabla la primera vez que se abre esta
            // version. Sin esto, el horario de la academia desapareceria.
            enSuTabla = db.registros("clase", ClaseProgramada.class);
            porConvertir.addAll(enSuTabla);
        }
        clases.setAll(enSuTabla);
        for (Sala sala : db.registros("sala", Sala.class)) {
            if (salas.stream().noneMatch(s -> s.nombre().equalsIgnoreCase(sala.nombre()))) salas.add(sala);
        }
        for (ClaseProgramada clase : clases) {
            if (salas.stream().noneMatch(s -> s.nombre().equalsIgnoreCase(clase.sala()))) salas.add(new Sala(clase.sala(), ""));
        }
        Set<String> salasEliminadas = new HashSet<>();
        db.registros("sala-eliminada", SalaEliminada.class)
                .forEach(s -> salasEliminadas.add(s.nombre().toLowerCase(Locale.ROOT)));
        salas.removeIf(s -> salasEliminadas.contains(s.nombre().toLowerCase(Locale.ROOT))
                && clases.stream().noneMatch(c -> c.sala().equalsIgnoreCase(s.nombre())));
        recargarInstructores();
        historialSorteos.setAll(db.registros("sorteo", HistorialSorteo.class));
        egresos.setAll(db.registros("egreso", Egreso.class));
        for (Disciplina d : db.registros("disciplina", Disciplina.class)) {
            if (!disciplinasCatalogo.contains(d.nombre())) disciplinasCatalogo.add(d.nombre());
        }
        siguienteBoletaSeq = db.siguienteBoleta();
    }

    /** Deja dentro la sesion del usuario que inicio sesion; todas las
     *  escrituras la exigen despues. */
    /** Clases que venian de la tabla de apoyo y hay que pasar a la suya. */
    private final List<ClaseProgramada> porConvertir = new ArrayList<>();

    public void sesion(academia.service.AccesoService.Sesion nueva) {
        db.sesion(nueva);
        // La conversion escribe, y escribir exige sesion: se hace en cuanto
        // alguien entra, no al cargar los datos.
        if (!porConvertir.isEmpty()) {
            List<ClaseProgramada> pendientes = List.copyOf(porConvertir);
            porConvertir.clear();
            for (ClaseProgramada clase : pendientes) {
                try {
                    db.escribir(c -> db.guardarClase(c, clase));
                } catch (RuntimeException sinInstructor) {
                    System.err.println("No se pudo convertir la clase " + clase.disciplina()
                            + ": " + sinInstructor.getMessage());
                }
            }
        }
    }

    /** Datos de la academia, leidos de la base cada vez. */
    public Academia academia() {
        return db.academia();
    }

    public void guardarAcademia(Academia a) {
        if (a.nombre() == null || a.nombre().isBlank()) {
            throw new IllegalArgumentException("La academia necesita un nombre.");
        }
        if (a.ruc() != null && !a.ruc().isBlank() && !a.ruc().matches("[0-9]{11}")) {
            throw new IllegalArgumentException("Si ingresas RUC, debe tener 11 dígitos numéricos.");
        }
        db.escribir(c -> db.guardarAcademia(c, a));
    }

    // ── Caja ────────────────────────────────────────────────────────────
    // La apertura y el cierre se delegan al servicio del backend, que ya los
    // tenia escritos y auditados; duplicarlos aqui seria la tercera copia de
    // la misma regla.

    /** Identificador de la caja abierta, o null si no hay ninguna. */
    public Long cajaAbierta() {
        return db.cajaAbierta();
    }

    public long abrirCaja(String responsable, BigDecimal saldoInicial) {
        try {
            long id = new academia.service.FinanzasService(db.sesion())
                    .abrirCaja(responsable, centimos(saldoInicial));
            return id;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo abrir la caja. " + e.getMessage(), e);
        }
    }

    public void cerrarCaja(BigDecimal contado) {
        Long abierta = cajaAbierta();
        if (abierta == null) throw new IllegalStateException("No hay ninguna caja abierta.");
        try {
            new academia.service.FinanzasService(db.sesion()).cerrarCaja(abierta, centimos(contado));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cerrar la caja. " + e.getMessage(), e);
        }
    }

    private static long centimos(BigDecimal monto) {
        return monto == null ? 0 : monto.movePointRight(2).longValueExact();
    }

    public void recargarDatos() {
        DatosDemo recientes = new DatosDemo();
        // La sesion viaja al objeto nuevo. Sin esto, recargar dejaba al usuario
        // fuera sin avisar: el objeto de datos era otro y no sabia quien estaba
        // dentro.
        academia.service.AccesoService.Sesion abierta = db.sesion();
        db = recientes.db;
        db.sesion(abierta);
        alumnos.setAll(recientes.alumnos);
        historialMatriculas.setAll(recientes.historialMatriculas);
        matriculas.setAll(recientes.matriculas);
        pagos.setAll(recientes.pagos);
        dniInstructores.clear();
        dniInstructores.putAll(recientes.dniInstructores);
        instructores.setAll(recientes.instructores);
        clases.setAll(recientes.clases);
        salas.setAll(recientes.salas);
        historialSorteos.setAll(recientes.historialSorteos);
        egresos.setAll(recientes.egresos);
        disciplinasCatalogo.setAll(recientes.disciplinasCatalogo);
        pesosPorAlumno.clear();
        asistenciasPorAlumno.clear();
        horariosPorAlumno.clear();
        liquidacionesPorInstructor.clear();
        siguienteBoletaSeq = Math.max(siguienteBoletaSeq, recientes.siguienteBoletaSeq);
    }

    private void recargarMatriculas() {
        historialMatriculas.setAll(db.matriculas());
        Set<String> vistos = new HashSet<>();
        matriculas.setAll(historialMatriculas.stream().filter(m -> vistos.add(m.codigo())).toList());
    }

    public List<Matricula> getHistorialMatriculas(String codigo) {
        return historialMatriculas.stream().filter(m -> m.codigo().equals(codigo)).toList();
    }

    public Matricula matriculaActual(String codigo) {
        return matriculas.stream().filter(m -> m.codigo().equals(codigo)).findFirst().orElse(null);
    }

    public String generarCodigoAlumno() {
        Set<String> codigosOcupados = new HashSet<>();
        try {
            codigosOcupados.addAll(db.codigosAlumnos());
        } catch (Exception ignored) {}
        alumnos.forEach(a -> codigosOcupados.add(a.codigo()));
        for (int i = 1001; i < 11000; i++) {
            String codigo = String.format(Locale.ROOT, "%04d", i);
            if (!codigosOcupados.contains(codigo)) return codigo;
        }
        return "1099";
    }

    private void validarAlumno(Alumno a) {
        if (!a.codigo().matches("\\d{4}") || !a.dni().matches("\\d{8}")) throw new IllegalArgumentException("Revisa el código y el DNI del alumno.");
        Alumno existente = buscarPorDni(a.dni());
        if (existente != null && !existente.codigo().equals(a.codigo())) throw new IllegalArgumentException("Este DNI ya está registrado. Abre la ficha del alumno para renovar su matrícula.");
    }

    private void validarMatricula(Matricula m) {
        Alumno a = buscarPorDni(m.alumnoDni());
        if (a == null || !a.codigo().equals(m.codigo())) throw new IllegalArgumentException("La matrícula debe usar la ficha existente del alumno y su DNI.");
        if (m.fechaInicio() == null || m.fechaFin() == null || m.fechaFin().isBefore(m.fechaInicio())) throw new IllegalArgumentException("Revisa las fechas de la matrícula.");
    }

    public void registrarAlumnoConMatricula(Alumno a, Matricula m) {
        validarAlumno(a);
        if (buscarPorDni(a.dni()) != null || buscarPorCodigo(a.codigo()) != null) throw new IllegalArgumentException("El alumno ya está registrado. Abre su ficha para renovar.");
        if (!a.codigo().equals(m.codigo()) || !a.dni().equals(m.alumnoDni())) throw new IllegalArgumentException("El DNI de la matrícula debe coincidir con el alumno.");
        db.escribir(c -> {
            db.guardarAlumno(c, a);
            db.guardarMatricula(c, null, m);
        });
        alumnos.add(0, a);
        matriculas.add(0, m);
        historialMatriculas.add(0, m);
    }

    public void actualizarMatricula(Matricula anterior, Matricula nueva) {
        validarMatricula(nueva);
        if (!anterior.codigo().equals(nueva.codigo())) throw new IllegalArgumentException("La matrícula pertenece a otro alumno.");
        db.escribir(c -> db.guardarMatricula(c, anterior, nueva));
        int idx = matriculas.indexOf(anterior);
        if (idx >= 0) matriculas.set(idx, nueva);
        else matriculas.add(0, nueva);
        historialMatriculas.add(0, nueva);
    }

    public void renovarMatricula(String codigo, LocalDate inicio, LocalDate fin) {
        Matricula anterior = matriculaActual(codigo);
        if (anterior == null) throw new IllegalArgumentException("El alumno todavía no tiene matrícula.");
        if (inicio == null || fin == null || fin.isBefore(inicio)) throw new IllegalArgumentException("Revisa las fechas de renovación.");
        if (!"Cancelada".equals(anterior.estado()) && !inicio.isAfter(anterior.fechaFin())) throw new IllegalArgumentException("La renovación debe iniciar después del " + anterior.fechaFin() + ".");
        Matricula nueva = new Matricula(codigo, anterior.alumnoNombre(), anterior.alumnoDni(), anterior.tipoPlan(), anterior.planDetalle(), anterior.disciplinas(), inicio, fin, anterior.precioTotal(), anterior.precioTotal(), "Pendiente", anterior.instructorAsignado());
        db.escribir(c -> db.renovarMatricula(c, anterior, nueva));
        int idx = matriculas.indexOf(anterior);
        if (idx >= 0) matriculas.set(idx, nueva);
        else matriculas.add(0, nueva);
        historialMatriculas.add(0, nueva);
    }

    // --- AlumnoService ---
    @Override public ObservableList<Alumno> getAlumnos() { return alumnos; }
    @Override public Alumno buscarPorCodigo(String codigo) {
        return alumnos.stream().filter(a -> a.codigo().equalsIgnoreCase(codigo)).findFirst().orElse(null);
    }
    @Override public Alumno buscarPorDni(String dni) {
        return alumnos.stream().filter(a -> a.dni().equalsIgnoreCase(dni)).findFirst().orElse(null);
    }
    @Override public void guardar(Alumno alumno) {
        validarAlumno(alumno);
        Alumno anterior = buscarPorCodigo(alumno.codigo());
        db.escribir(c -> {
            db.guardarAlumno(c, alumno);
            if (anterior != null && !anterior.estado().equals(alumno.estado())) {
                DatabaseSync.cambio(c, "INSERT INTO historial_alumnos(alumno_id,evento,detalle) SELECT estudiante_id,'estado',? FROM alumnos WHERE codigo=?", alumno.estado(), alumno.codigo());
            }
        });
        int indice = alumnos.indexOf(anterior);
        if (indice < 0) alumnos.add(0, alumno);
        else alumnos.set(indice, alumno);
    }
    @Override public void actualizar(Alumno alumno) {
        guardar(alumno);
    }

    public void cambiarEstadoAlumno(String codigo, boolean activo) {
        Alumno a = buscarPorCodigo(codigo);
        if (a == null) throw new IllegalArgumentException("El alumno ya no está disponible. Actualiza la lista.");
        guardar(new Alumno(a.codigo(), a.dni(), a.nombres(), a.apellidos(), a.telefono(), a.correo(), a.fechaNacimiento(), activo ? "Activo" : "Inactivo"));
    }

    public record PagoAnulable(long id, String referencia, BigDecimal monto, LocalDate fecha) {}

    public List<PagoAnulable> pagosAnulables(String codigo) {
        return db.pagosAnulables(codigo, LocalDate.now(ZoneId.of("America/Lima")));
    }

    public void eliminarAlumno(String codigo, Set<Long> pagosAAnular) {
        Alumno alumno = buscarPorCodigo(codigo);
        if (alumno == null) throw new IllegalArgumentException("El alumno ya no está disponible. Actualiza la lista.");
        db.escribir(c -> DatabaseSync.eliminarAlumno(c, codigo, pagosAAnular, LocalDate.now(ZoneId.of("America/Lima"))));
        alumnos.remove(alumno);
        recargarMatriculas();
        pagos.setAll(db.pagos());
        pesosPorAlumno.remove(codigo);
        asistenciasPorAlumno.remove(codigo);
        horariosPorAlumno.remove(codigo);
    }
    @Override public int getTotalAlumnos() { return alumnos.size(); }
    @Override public int getActivos() { return (int) alumnos.stream().filter(a -> "Activo".equals(a.estado())).count(); }     
    @Override public int getAlumnosPorVencer() { return getMatriculasPorVencer(); }    
    @Override public ObservableList<ControlPeso> getHistorialPeso(String codigoAlumno) {
        return pesosPorAlumno.computeIfAbsent(codigoAlumno, k -> {
            try { return FXCollections.observableArrayList(db.pesos(k)); }
            catch (Exception e) { return FXCollections.observableArrayList(); }
        });
    }
    @Override public void registrarPeso(String codigoAlumno, ControlPeso peso) {
        // El servicio del backend ya rechazaba los pesos imposibles; la interfaz
        // aceptaba cualquier numero y escribia por su cuenta.
        if (peso.pesoKg() == null || peso.pesoKg().signum() <= 0
                || peso.pesoKg().compareTo(new BigDecimal("700")) >= 0) {
            throw new IllegalArgumentException("El peso debe estar entre 0 y 700 kg.");
        }
        if (peso.fecha() == null || peso.fecha().isAfter(LocalDate.now(ZoneId.of("America/Lima")))) {
            throw new IllegalArgumentException("La fecha de la medición no puede estar en el futuro.");
        }
        db.guardarPeso(codigoAlumno, peso);
        getHistorialPeso(codigoAlumno).setAll(db.pesos(codigoAlumno));
    }

    /** Diferencia con la medicion inmediatamente anterior, o null si es la
     *  primera. La columna de la ficha enseñaba «Estable» siempre, fuera cual
     *  fuera el cambio: un dato fijo donde el requisito pide una comparacion. */
    public BigDecimal variacionPeso(String codigoAlumno, ControlPeso medicion) {
        if (medicion == null || medicion.fecha() == null) return null;
        return getHistorialPeso(codigoAlumno).stream()
                .filter(p -> p.fecha() != null && p.fecha().isBefore(medicion.fecha()))
                .max(java.util.Comparator.comparing(ControlPeso::fecha))
                .map(anterior -> medicion.pesoKg().subtract(anterior.pesoKg()))
                .orElse(null);
    }

    /** La medicion mas reciente, por fecha. La ficha la sacaba por posicion
     *  —el ultimo elemento de la lista— y la lista viene de mas nueva a mas
     *  vieja, asi que ensenaba justo la primera medicion de todas. */
    public ControlPeso ultimaMedicion(String codigoAlumno) {
        return getHistorialPeso(codigoAlumno).stream()
                .filter(p -> p.fecha() != null)
                .max(java.util.Comparator.comparing(ControlPeso::fecha))
                .orElse(null);
    }

    /** Cuando toca la siguiente medicion, segun el intervalo configurado. */
    public LocalDate proximaMedicion(String codigoAlumno) {
        return getHistorialPeso(codigoAlumno).stream()
                .map(ControlPeso::fecha).filter(java.util.Objects::nonNull)
                .max(LocalDate::compareTo)
                .map(ultima -> ultima.plusDays(db.parametro("intervalo_peso_dias", 15)))
                .orElse(null);
    }
    @Override public ObservableList<AsistenciaHistorial> getHistorialAsistencia(String codigoAlumno) {
        return asistenciasPorAlumno.computeIfAbsent(codigoAlumno, k -> {
            try { return FXCollections.observableArrayList(db.asistencias(k)); }
            catch (Exception e) { return FXCollections.observableArrayList(); }
        });
    }

    public ObservableList<HorarioAlumnoItem> getHorariosAlumno(String codigoAlumno) {
        return horariosPorAlumno.computeIfAbsent(codigoAlumno, k -> {
            try {
                var guardados = db.registros("horario:" + k, HorarioAlumnoItem.class);
                return FXCollections.observableArrayList(guardados.stream().map(this::alDia).toList());
            } catch (Exception e) { return FXCollections.observableArrayList(); }
        });
    }

    /** Refresca la asignacion con los datos vivos de su clase. Lo guardado es
     *  una copia del texto, y si la clase cambia de hora, de sala o de
     *  instructor la copia se queda mintiendo. */
    private HorarioAlumnoItem alDia(HorarioAlumnoItem item) {
        if (item.claseId() == null || item.claseId().isBlank()) return item;
        return clases.stream().filter(c -> c.id().equals(item.claseId())).findFirst()
                .map(c -> new HorarioAlumnoItem(item.id(), item.claseId(), item.plan(),
                        c.disciplina(), c.horaInicio() + " – " + c.horaFin(),
                        String.join(", ", c.dias()), c.sala(), c.instructor(), item.estado()))
                .orElse(item);
    }

    /** Revienta si la clase ya esta llena y el alumno no estaba dentro. */
    private void exigirSitio(String codigoAlumno, HorarioAlumnoItem item) {
        if (item.claseId() == null || item.claseId().isBlank()) return;
        ClaseProgramada clase = clases.stream().filter(c -> c.id().equals(item.claseId()))
                .findFirst().orElse(null);
        if (clase == null) return;
        boolean yaEstaba = getHorariosAlumno(codigoAlumno).stream()
                .anyMatch(h -> item.claseId().equals(h.claseId()));
        if (!yaEstaba && clase.cupoOcupado() >= clase.cupoMaximo()) {
            throw new IllegalStateException("La clase de " + clase.disciplina() + " está llena ("
                    + clase.cupoOcupado() + " de " + clase.cupoMaximo() + ").");
        }
    }

    public void agregarHorarioAlumno(String codigoAlumno, HorarioAlumnoItem item) {
        exigirSitio(codigoAlumno, item);
        db.guardarRegistro("horario:" + codigoAlumno, item.id(), item);
        getHorariosAlumno(codigoAlumno).removeIf(h -> h.id().equals(item.id()));
        getHorariosAlumno(codigoAlumno).add(alDia(item));
        refrescarClases();
    }

    /** Vuelve a leer las clases para que el cupo ocupado quede al dia. */
    private void refrescarClases() {
        clases.setAll(db.clases());
    }

    public void eliminarHorarioAlumno(String codigo, HorarioAlumnoItem item) {
        db.eliminarRegistro("horario:" + codigo, item.id());
        getHorariosAlumno(codigo).remove(item);
        refrescarClases();
    }

    public void guardarPlanAlumno(String codigo, HorarioAlumnoItem horario, Matricula nueva) {
        validarMatricula(nueva);
        exigirSitio(codigo, horario);
        Matricula anterior = matriculaActual(codigo);
        db.escribir(c -> {
            db.guardarMatricula(c, anterior, nueva);
            DatabaseSync.detalle(c, "horario:" + codigo, horario.id(), horario);
        });
        recargarMatriculas();
        getHorariosAlumno(codigo).removeIf(h -> h.id().equals(horario.id()));
        getHorariosAlumno(codigo).add(alDia(horario));
        refrescarClases();
    }

    // --- MatriculaService ---
    @Override public ObservableList<Matricula> getMatriculas() { return matriculas; }
    @Override public void registrarMatricula(Matricula matricula) {
        validarMatricula(matricula);
        if (matriculaActual(matricula.codigo()) != null) throw new IllegalArgumentException("Este DNI ya tiene una matrícula. Usa Renovar matrícula desde su ficha.");
        db.escribir(c -> db.guardarMatricula(c, null, matricula));
        recargarMatriculas();
    }
    @Override public void congelarMatricula(Matricula matricula, int dias, String motivo) {
        Matricula m = matriculaActual(matricula.codigo());
        if (m == null) return;
        if (dias < 1) throw new IllegalArgumentException("La congelación debe durar al menos un día.");
        // El vencimiento NO se toca aquí. Se corre al reactivar, por los días que
        // la pausa duró de verdad: así el que vuelve antes no se lleva días de
        // regalo y el que vuelve después no los pierde.
        Matricula nueva = new Matricula(m.codigo(), m.alumnoNombre(), m.alumnoDni(), m.tipoPlan(),
                m.planDetalle(), m.disciplinas(), m.fechaInicio(), m.fechaFin(), m.precioTotal(),
                m.saldoPendiente(), "Congelada", m.instructorAsignado());
        db.escribir(c -> db.congelar(c, m, nueva, motivo));
        int idx = matriculas.indexOf(m);
        if (idx >= 0) matriculas.set(idx, nueva);
        else matriculas.add(0, nueva);
        historialMatriculas.add(0, nueva);
    }
    @Override public void retomarMatricula(Matricula matricula) {
        Matricula m = matriculaActual(matricula.codigo());
        if (m == null) return;
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Lima"));
        LocalDate desdeCuando = db.inicioDePausa(m);
        long dias = desdeCuando == null ? 0
                : Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(desdeCuando, hoy));
        Matricula nueva = new Matricula(m.codigo(), m.alumnoNombre(), m.alumnoDni(), m.tipoPlan(),
                m.planDetalle(), m.disciplinas(), m.fechaInicio(), m.fechaFin().plusDays(dias),
                m.precioTotal(), m.saldoPendiente(), "Activa", m.instructorAsignado());
        db.escribir(c -> db.reactivar(c, m, nueva, hoy, dias));
        int idx = matriculas.indexOf(m);
        if (idx >= 0) matriculas.set(idx, nueva);
        else matriculas.add(0, nueva);
        historialMatriculas.add(0, nueva);
    }
    @Override public int getActivas() { return (int) matriculas.stream().filter(m -> "Activa".equals(m.estado())).count(); }    
    @Override public int getCongeladas() { return (int) matriculas.stream().filter(m -> "Congelada".equals(m.estado())).count(); }  
    @Override public int getMatriculasPorVencer() { return (int) matriculas.stream().filter(m -> !m.fechaFin().isBefore(LocalDate.now()) && !m.fechaFin().isAfter(LocalDate.now().plusDays(7))).count(); }    

    // --- PagoService ---
    @Override public ObservableList<Pago> getPagos() { return pagos; }
    @Override public void registrarPago(Pago pago) {
        if (pago.monto() == null || pago.monto().signum() <= 0) throw new IllegalArgumentException("El pago debe ser mayor que cero.");
        Matricula m = matriculaActual(pago.codigo());
        if (m == null) throw new IllegalArgumentException("El alumno debe tener matrícula antes de registrar un pago.");
        if (pagos.stream().anyMatch(p -> !pago.numeroBoleta().isBlank() && p.numeroBoleta().equals(pago.numeroBoleta()))) throw new IllegalArgumentException("Esta nota de venta ya fue registrada.");
        db.escribir(c -> db.guardarPago(c, m, pago));
        pagos.add(0, pago);
        if (m != null) {
            BigDecimal nuevoSaldo = m.saldoPendiente().subtract(pago.monto());
            if (nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) nuevoSaldo = BigDecimal.ZERO;
            String nuevoEstado = nuevoSaldo.compareTo(BigDecimal.ZERO) == 0 ? "Activa" : m.estado();
            Matricula act = new Matricula(m.codigo(), m.alumnoNombre(), m.alumnoDni(), m.tipoPlan(), m.planDetalle(), m.disciplinas(), m.fechaInicio(), m.fechaFin(), m.precioTotal(), nuevoSaldo, nuevoEstado, m.instructorAsignado());
            // El identificador viaja al objeto nuevo; si no, el segundo cobro al
            // mismo alumno no encontraba su matricula y se perdia en silencio.
            db.heredarMatricula(m, act);
            int idx = matriculas.indexOf(m);
            if (idx >= 0) matriculas.set(idx, act);
        }
    }
    @Override public String generarSiguienteBoleta() {
        return String.format(Locale.ROOT, "NV-%06d", siguienteBoletaSeq++);
    }
    @Override public ObservableList<Pago> getPagosAlumno(String codigoAlumno) {
        return new javafx.collections.transformation.FilteredList<>(pagos, p -> p.codigo().equals(codigoAlumno));
    }

    // --- InstructorService ---
    @Override public ObservableList<Instructor> getInstructores() { return instructores; }
    public String dniInstructor(Instructor instructor) {
        return dniInstructores.getOrDefault(instructor, "");
    }

    private void recargarInstructores() {
        var registros = db.instructores();
        List<Instructor> nuevos = new ArrayList<>();
        dniInstructores.clear();
        for (var registro : registros) {
            Instructor i = registro.instructor();
            List<String> disciplinas = clases.stream().filter(c -> c.instructor().equals(i.nombre()))
                    .map(ClaseProgramada::disciplina).distinct().toList();
            var instructor = new Instructor(i.nombre(), i.iniciales(), disciplinas, i.telefono(), i.tarifaHora(), i.estado());
            nuevos.add(instructor);
            dniInstructores.put(instructor, registro.dni());
        }
        instructores.setAll(nuevos);
    }

    @Override public void guardar(Instructor instructor) {
        db.escribir(c -> db.guardarInstructor(c, instructor));
        recargarInstructores();
    }

    public void guardarInstructor(Instructor instructor, String dni, String correo) {
        if (!dni.matches("\\d{8}")) throw new IllegalArgumentException("El DNI debe tener 8 dígitos.");
        db.escribir(c -> {
            db.guardarInstructor(c, instructor);
            DatabaseSync.cambio(c, "UPDATE instructores SET dni=?,email=? WHERE nombre=?", dni, correo, instructor.nombre());
        });
        recargarInstructores();
    }

    public void eliminarInstructor(String nombre) {
        if (instructores.stream().noneMatch(i -> i.nombre().equals(nombre))) throw new IllegalArgumentException("El instructor ya no está disponible. Actualiza la lista.");
        db.escribir(c -> db.eliminarInstructor(c, nombre));
        recargarInstructores();
        liquidacionesPorInstructor.remove(nombre);
    }
    @Override public ObservableList<DetalleLiquidacion> getLiquidacion(String instructorNombre, String mes) {
        var lista = liquidacionesPorInstructor.computeIfAbsent(instructorNombre, k -> FXCollections.observableArrayList(db.registros("liquidacion:" + k, DetalleLiquidacion.class)));
        return new javafx.collections.transformation.FilteredList<>(lista, d -> enPeriodo(d.fecha(), mes));
    }
    @Override public void aplicarDescuento(DetalleLiquidacion item) {
        for (var entrada : liquidacionesPorInstructor.entrySet()) {
            int indice = entrada.getValue().indexOf(item);
            if (indice < 0 || item.descuentoAplicado()) continue;
            var nuevo = new DetalleLiquidacion(item.fecha(), item.horaProgramada(), item.horaEntrada(), item.retrasoMinutos(), true, item.subtotal().multiply(new BigDecimal("0.70")));
            db.guardarRegistro("liquidacion:" + entrada.getKey(), item.fecha() + ":" + item.horaProgramada(), nuevo);
            entrada.getValue().set(indice, nuevo);
            return;
        }
    }
    @Override public void registrarPagoInstructor(String instructor, BigDecimal monto, LocalDate fecha, String metodo) {
        // El pago al instructor deja su liquidacion y su egreso en la caja; la
        // copia en la tabla de apoyo se mantiene para el historial que pinta
        // Finanzas mientras esa vista no lea de movimientos_caja.
        db.escribir(c -> db.pagarInstructor(c, instructor, monto, fecha, metodo));
        agregarEgreso(new Egreso(fecha, instructor, monto, metodo));
    }

    // --- ClaseService ---
    public ObservableList<Sala> getSalas() { return salas; }

    public Sala crearSala(String nombre, String descripcion) {
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isBlank()) throw new IllegalArgumentException("Ingresa el nombre de la sala.");
        if (salas.stream().anyMatch(s -> s.nombre().equalsIgnoreCase(limpio))) throw new IllegalArgumentException("Ya existe una sala con ese nombre.");
        Sala nueva = new Sala(limpio, descripcion == null ? "" : descripcion.trim());
        db.escribir(c -> {
            DatabaseSync.detalle(c, "sala", limpio.toLowerCase(Locale.ROOT), nueva);
            DatabaseSync.cambio(c, "DELETE FROM ui_registros WHERE tipo=? AND clave=?",
                    "sala-eliminada", limpio.toLowerCase(Locale.ROOT));
        });
        salas.add(nueva);
        return nueva;
    }

    public void eliminarSala(Sala sala) {
        if (sala == null || !salas.contains(sala))
            throw new IllegalArgumentException("Selecciona una sala registrada.");
        if (clases.stream().anyMatch(c -> c.sala().equalsIgnoreCase(sala.nombre())
                || c.sala().equalsIgnoreCase(sala.etiqueta())))
            throw new IllegalArgumentException("La sala tiene horarios asignados. Reasigna o elimina esos horarios primero.");
        String clave = sala.nombre().toLowerCase(Locale.ROOT);
        db.escribir(c -> {
            DatabaseSync.cambio(c, "DELETE FROM ui_registros WHERE tipo=? AND clave=?", "sala", clave);
            // Las salas iniciales también deben permanecer eliminadas al reabrir.
            DatabaseSync.detalle(c, "sala-eliminada", clave, new SalaEliminada(sala.nombre()));
        });
        salas.remove(sala);
    }

    public String nombreSala(String etiqueta) {
        return salas.stream().filter(s -> s.etiqueta().equals(etiqueta) || s.nombre().equals(etiqueta)).map(Sala::nombre).findFirst().orElse(etiqueta);
    }

    @Override public ObservableList<ClaseProgramada> getClases() { return clases; }
    @Override public void guardar(ClaseProgramada clase) {
        if (clase.cupoMaximo() <= 0 || !LocalTime.parse(clase.horaFin()).isAfter(LocalTime.parse(clase.horaInicio()))) throw new IllegalArgumentException("Revisa el horario y la capacidad de la clase.");
        // Bajar el cupo por debajo de los que ya estan dentro deja la clase en
        // «5 de 2»: el numero deja de querer decir nada y el sitio que impide
        // meter a otro alumno pasa a estar siempre lleno.
        int dentro = db.ocupacionPorClase().getOrDefault(clase.id(), 0);
        if (clase.cupoMaximo() < dentro) {
            throw new IllegalArgumentException("La clase ya tiene " + dentro + " alumno(s) asignado(s): "
                    + "el cupo no puede quedar en " + clase.cupoMaximo() + ".");
        }
        db.escribir(c -> db.guardarClase(c, clase));
        int indice = -1;
        for (int i = 0; i < clases.size(); i++) if (clases.get(i).id().equals(clase.id())) indice = i;
        if (indice >= 0) clases.set(indice, clase);
        else clases.add(clase);
        recargarInstructores();
    }
    @Override public void eliminar(ClaseProgramada clase) {
        db.escribir(c -> db.eliminarClase(c, clase.id()));
        clases.remove(clase);
        recargarInstructores();
    }

    public ObservableList<String> getDisciplinasCatalogo() {
        return disciplinasCatalogo;
    }

    public void agregarDisciplina(String disciplina) {
        if (disciplina == null || disciplina.isBlank()) return;
        String lim = disciplina.trim();
        for (String d : disciplinasCatalogo) {
            if (d.equalsIgnoreCase(lim)) return;
        }
        db.guardarRegistro("disciplina", lim, new Disciplina(lim));
        disciplinasCatalogo.add(lim);
    }

    public static String extraerDisciplina(String clase) {
        if (clase == null || clase.isBlank()) return "General";
        String d = clase;
        if (d.contains("–")) {
            String[] parts = d.split("–");
            d = parts.length > 1 ? parts[1].trim() : parts[0].trim();
        } else if (d.contains("-")) {
            String[] parts = d.split("-");
            d = parts.length > 1 ? parts[1].trim() : parts[0].trim();
        }
        if (d.contains("(")) {
            d = d.substring(0, d.indexOf("(")).trim();
        }
        return d.trim();
    }

    private boolean puedeAsistir(Alumno a, Matricula m, LocalDate fecha, String disciplina) {
        if (a == null || m == null || !"Activo".equals(a.estado()) || "Congelada".equals(m.estado()) || "Cancelada".equals(m.estado())) return false;
        if (fecha.isBefore(m.fechaInicio()) || fecha.isAfter(m.fechaFin()) || m.saldoPendiente().signum() > 0) return false;
        return m.disciplinas().stream().anyMatch(d -> d.equalsIgnoreCase(disciplina)) || getHorariosAlumno(a.codigo()).stream().anyMatch(h -> h.disciplina().equalsIgnoreCase(disciplina));
    }

    public static int diaSemana(String dia) {
        String limpio = java.text.Normalizer.normalize(dia.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return switch (limpio) {
            case "l", "lun", "lunes" -> 1;
            case "m", "mar", "martes" -> 2;
            case "x", "mie", "miercoles" -> 3;
            case "j", "jue", "jueves" -> 4;
            case "v", "vie", "viernes" -> 5;
            case "s", "sab", "sabado" -> 6;
            case "d", "dom", "domingo" -> 7;
            default -> 0;
        };
    }

    // --- AsistenciaService ---
    @Override public ObservableList<AsistenciaAlumno> getAsistenciasAlumnos(LocalDate fecha, String clase) {
        var lista = FXCollections.<AsistenciaAlumno>observableArrayList();
        String disciplina = extraerDisciplina(clase);
        // Si la opcion elegida identifica una clase concreta, se listan los
        // alumnos asignados a ELLA. Antes salian todos los de la disciplina, de
        // modo que con dos clases de Salsa a horas distintas la administradora
        // veia en la lista a alumnos que no le tocaban.
        ClaseProgramada laClase = claseDeLaOpcion(clase);
        for (Alumno a : alumnos) {
            Matricula m = matriculaActual(a.codigo());
            if (!puedeAsistir(a, m, fecha, disciplina)) continue;
            if (laClase != null && !leToca(a.codigo(), laClase, disciplina)) continue;
            AsistenciaHistorial asistencia = getHistorialAsistencia(a.codigo()).stream().filter(h -> h.fecha().equals(fecha) && h.disciplina().equalsIgnoreCase(disciplina)).findFirst().orElse(null);
            String estado = asistencia == null ? "Sin registrar" : asistencia.estado();
            String hora = estado.contains("(") ? estado.substring(estado.indexOf('(') + 1, estado.indexOf(')')) : "";
            lista.add(new AsistenciaAlumno(a.codigo(), a.nombreCompleto(), estado, hora));
        }
        return lista;
    }
    /** Clase que nombra la opcion «hora – disciplina (instructor)» del
     *  desplegable, o null si la opcion es solo una disciplina sin horario. */
    private ClaseProgramada claseDeLaOpcion(String opcion) {
        if (opcion == null) return null;
        var iguales = clases.stream()
                .filter(c -> opcion.equals(c.horaInicio() + " – " + c.disciplina() + " (" + c.instructor() + ")"))
                .toList();
        // Dos clases con el mismo texto son indistinguibles para quien elige.
        // Quedarse con la primera escondería a los alumnos de la otra sin que
        // nadie lo note, y una falta no registrada no se recupera: se listan
        // todos, que es lo que se veía antes, y el duplicado queda a la vista.
        return iguales.size() == 1 ? iguales.get(0) : null;
    }

    /** Al alumno le toca esta clase si esta asignado a ella. Si no tiene
     *  ninguna asignacion de esa disciplina, se le sigue listando: no se le
     *  puede dejar fuera de la asistencia por no haberle puesto turno. */
    private boolean leToca(String codigo, ClaseProgramada clase, String disciplina) {
        var suyas = getHorariosAlumno(codigo);
        if (suyas.stream().anyMatch(h -> clase.id().equals(h.claseId()))) return true;
        return suyas.stream().noneMatch(h -> h.claseId() != null
                && h.disciplina() != null && h.disciplina().equalsIgnoreCase(disciplina));
    }

    @Override public ObservableList<AsistenciaInstructor> getAsistenciasInstructores(LocalDate fecha) {
        var lista = FXCollections.<AsistenciaInstructor>observableArrayList();
        List<AsistenciaInstructor> guardadas = db.registros("entrada-instructor:" + fecha, AsistenciaInstructor.class);
        for (ClaseProgramada clase : clases) {
            if (!clase.dias().stream().anyMatch(d -> diaSemana(d) == fecha.getDayOfWeek().getValue())) continue;
            String nombre = clase.disciplina() + " (" + clase.horaInicio() + " - " + clase.horaFin() + ")";
            lista.add(guardadas.stream().filter(a -> a.instructor().equals(clase.instructor()) && a.clase().equals(nombre)).findFirst().orElse(new AsistenciaInstructor(clase.instructor(), nombre, clase.horaInicio(), "", 0)));
        }
        return lista;
    }
    @Override public boolean marcarAsistenciaAlumno(String codigo, LocalDate fecha) {
        return marcarAsistenciaAlumno(codigo, fecha, "General");
    }
    @Override public boolean marcarAsistenciaAlumno(String codigo, LocalDate fecha, String clase) {
        String disciplina = extraerDisciplina(clase);
        Matricula m = matriculaActual(codigo);
        if (!puedeAsistir(buscarPorCodigo(codigo), m, fecha, disciplina)) return false;
        if (getHistorialAsistencia(codigo).stream().anyMatch(h -> h.fecha().equals(fecha) && h.disciplina().equalsIgnoreCase(disciplina))) return true;
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        db.guardarAsistencia(codigo, m, new AsistenciaHistorial(fecha, disciplina, "Asistió (" + hora + ")"), hora);
        getHistorialAsistencia(codigo).setAll(db.asistencias(codigo));
        return true;
    }
    @Override public void marcarEntradaInstructor(String instructor, String clase, LocalDate fecha) {
        if (db.registros("entrada-instructor:" + fecha, AsistenciaInstructor.class).stream().anyMatch(a -> a.instructor().equals(instructor) && a.clase().equals(clase))) return;
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String programada = clases.stream().filter(c -> clase.startsWith(c.disciplina()) && c.instructor().equals(instructor)).map(ClaseProgramada::horaInicio).findFirst().orElse(hora);
        int retraso = (int) Math.max(0, java.time.temporal.ChronoUnit.MINUTES.between(LocalTime.parse(programada), LocalTime.parse(hora)));
        Instructor docente = instructores.stream().filter(i -> i.nombre().equals(instructor)).findFirst().orElseThrow();
        DetalleLiquidacion detalle = new DetalleLiquidacion(fecha, programada, hora, retraso, false, docente.tarifaHora());
        db.escribir(c -> {
            DatabaseSync.cambio(c, "INSERT INTO asistencias_instructores(instructor_id,fecha,hora_ingreso) SELECT id,?,? FROM instructores WHERE nombre=?", fecha, hora + ":00", instructor);
            DatabaseSync.detalle(c, "entrada-instructor:" + fecha, instructor + ":" + clase, new AsistenciaInstructor(instructor, clase, programada, hora, retraso));
            DatabaseSync.detalle(c, "liquidacion:" + instructor, fecha + ":" + programada, detalle);
        });
        liquidacionesPorInstructor.remove(instructor);
    }

    record SalidaInstructor(String instructor, String clase, String hora) {}

    public boolean salidaInstructorMarcada(String instructor, String clase, LocalDate fecha) {
        return db.registros("salida-instructor:" + fecha, SalidaInstructor.class).stream().anyMatch(s -> s.instructor().equals(instructor) && s.clase().equals(clase));
    }

    public void marcarSalidaInstructor(AsistenciaInstructor asistencia, LocalDate fecha) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        db.escribir(c -> {
            DatabaseSync.detalle(c, "salida-instructor:" + fecha, asistencia.instructor() + ":" + asistencia.clase(), new SalidaInstructor(asistencia.instructor(), asistencia.clase(), hora));
            DatabaseSync.cambio(c, "UPDATE asistencias_instructores SET hora_salida=? WHERE instructor_id=(SELECT id FROM instructores WHERE nombre=?) AND fecha=? AND hora_ingreso=?", hora, asistencia.instructor(), fecha, asistencia.horaEntradaReal() + ":00");
        });
    }

    // --- SorteoService ---
    @Override public ObservableList<ParticipanteSorteo> getParticipantes() {
        var lista = FXCollections.<ParticipanteSorteo>observableArrayList();
        for (Alumno a : alumnos) {
            Matricula m = matriculaActual(a.codigo());
            if (m == null) continue;
            LocalDate primera = historialMatriculas.stream().filter(h -> h.codigo().equals(a.codigo())).map(Matricula::fechaInicio).min(LocalDate::compareTo).orElse(m.fechaInicio());
            int meses = (int) Math.max(0, java.time.temporal.ChronoUnit.MONTHS.between(primera, LocalDate.now()));
            lista.add(new ParticipanteSorteo(a.codigo(), a.nombreCompleto(), meses, meses >= 3 && "Activo".equals(a.estado()) && !m.fechaFin().isBefore(LocalDate.now()) && !"Congelada".equals(m.estado())));
        }
        return lista;
    }
    @Override public ObservableList<HistorialSorteo> getHistorial() { return historialSorteos; }
    @Override public ParticipanteSorteo sortear(String tipoBeneficio, String descripcionPremio) {
        var elegibles = getParticipantes().stream().filter(ParticipanteSorteo::elegible).toList();
        if (elegibles.isEmpty()) {
            elegibles = getParticipantes().stream().filter(p -> p.mesesAntiguedad() >= 1).toList();
        }
        if (elegibles.isEmpty()) {
            elegibles = getParticipantes();
        }
        if (elegibles.isEmpty()) return null;
        ParticipanteSorteo ganador = elegibles.get(new Random().nextInt(elegibles.size()));
        HistorialSorteo registro = new HistorialSorteo(LocalDate.now(), ganador.alumnoNombre(), descripcionPremio, "Pendiente entrega");
        try {
            db.guardarRegistro("sorteo", UUID.randomUUID().toString(), registro);
        } catch (Exception ignored) {}
        historialSorteos.add(0, registro);
        return ganador;
    }

    private static boolean enPeriodo(LocalDate fecha, String periodo) {
        if (periodo == null || periodo.isBlank()) return true;
        String mes = fecha.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE")));
        return mes.equalsIgnoreCase(periodo) || ("Año " + fecha.getYear()).equalsIgnoreCase(periodo);
    }

    // --- FinanzasService ---
    @Override public BigDecimal getTotalIngresos(String periodo) {
        return pagos.stream().filter(p -> "Pagado".equals(p.estado()) && enPeriodo(p.fecha(), periodo)).map(Pago::monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    @Override public BigDecimal getTotalEgresos(String periodo) {
        return egresos.stream().filter(e -> enPeriodo(e.fecha(), periodo)).map(Egreso::monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    @Override public BigDecimal getBalanceNeto(String periodo) {
        return getTotalIngresos(periodo).subtract(getTotalEgresos(periodo));
    }
    @Override public Map<String, double[]> getIngresosVsEgresosMensuales() {
        Map<String, double[]> mapa = new LinkedHashMap<>();
        java.time.YearMonth ahora = java.time.YearMonth.now();
        java.time.YearMonth primerMovimiento = java.util.stream.Stream.concat(
                        pagos.stream().filter(p -> "Pagado".equals(p.estado())).map(Pago::fecha),
                        egresos.stream().map(Egreso::fecha))
                .filter(java.util.Objects::nonNull)
                .map(java.time.YearMonth::from)
                .filter(mes -> !mes.isAfter(ahora))
                .min(java.time.YearMonth::compareTo)
                .orElse(ahora);

        for (java.time.YearMonth mes = primerMovimiento; !mes.isAfter(ahora); mes = mes.plusMonths(1)) {
            String periodo = mes.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE")));
            mapa.put(mes.toString(), new double[]{getTotalIngresos(periodo).doubleValue(), getTotalEgresos(periodo).doubleValue()});
        }
        return mapa;
    }
    @Override public Map<String, BigDecimal> getEgresosPorInstructor(String periodo) {
        Map<String, BigDecimal> mapa = new LinkedHashMap<>();
        egresos.stream().filter(e -> enPeriodo(e.fecha(), periodo)).forEach(e -> mapa.merge(e.instructor(), e.monto(), BigDecimal::add));
        return mapa;
    }
    @Override public ObservableList<Egreso> getHistorialEgresos() { return egresos; }
    @Override public void agregarEgreso(Egreso egreso) {
        if (egreso.monto().signum() <= 0) throw new IllegalArgumentException("El egreso debe ser mayor que cero.");
        db.guardarRegistro("egreso", UUID.randomUUID().toString(), egreso);
        egresos.add(0, egreso);
    }

    // --- ReporteService ---
    @Override public ObservableList<FilaReporte> generarReporte(String tipo, LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) throw new IllegalArgumentException("Revisa el intervalo de fechas del reporte.");
        var filas = FXCollections.<FilaReporte>observableArrayList();
        if ("Pagos pendientes por alumno".equals(tipo)) {
            matriculas.stream().filter(m -> m.saldoPendiente().signum() > 0 && !m.fechaInicio().isBefore(desde) && !m.fechaInicio().isAfter(hasta))
                    .forEach(m -> filas.add(new FilaReporte(m.fechaInicio(), m.codigo(), m.alumnoNombre(), String.join(", ", m.disciplinas()), m.estado(), m.saldoPendiente())));
            return filas;
        }
        if ("Asistencia".equals(tipo)) {
            for (Alumno a : alumnos) getHistorialAsistencia(a.codigo()).stream().filter(h -> !h.fecha().isBefore(desde) && !h.fecha().isAfter(hasta))
                    .forEach(h -> filas.add(new FilaReporte(h.fecha(), a.codigo(), a.nombreCompleto(), h.disciplina(), h.estado(), BigDecimal.ZERO)));
            return filas;
        }
        if ("Alumnos".equals(tipo)) {
            for (Alumno a : alumnos) {
                Matricula m = matriculaActual(a.codigo());
                if (m != null && !m.fechaInicio().isBefore(desde) && !m.fechaInicio().isAfter(hasta)) filas.add(new FilaReporte(m.fechaInicio(), a.codigo(), a.nombreCompleto(), String.join(", ", m.disciplinas()), a.estado(), BigDecimal.ZERO));
            }
            return filas;
        }
        return FXCollections.observableArrayList(pagos.stream().filter(p -> "Pagado".equals(p.estado()) && !p.fecha().isBefore(desde) && !p.fecha().isAfter(hasta)).map(p -> new FilaReporte(p.fecha(), p.numeroBoleta(), p.alumnoNombre(), getHistorialMatriculas(p.codigo()).stream().map(m -> String.join(", ", m.disciplinas())).filter(d -> !d.isBlank()).findFirst().orElse(""), p.metodo(), p.monto())).toList());
    }
    @Override public BigDecimal getTotalPeriodo(String tipo, LocalDate desde, LocalDate hasta) {
        return generarReporte(tipo, desde, hasta).stream().map(FilaReporte::monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // --- ConsultaDocumentoService ---
    @Override public ResultadoDni consultarDni(String dni) {
        Alumno registrado = buscarPorDni(dni);
        if (registrado != null) return new ResultadoDni(dni, registrado.nombres(), registrado.apellidos());
        return dni != null && dni.matches("\\d{8}") ? new ScrallDniService().consultar(dni) : new ResultadoDni(dni, "", "");
    }
    @Override public ResultadoRuc consultarRuc(String ruc) {
        return new ResultadoRuc(ruc, "", "");
    }
}
