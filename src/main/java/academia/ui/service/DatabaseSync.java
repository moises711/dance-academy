package academia.ui.service;

import academia.db.Database;
import academia.service.AccesoService;
import academia.ui.model.Models.*;

import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Adaptador de la interfaz. Los datos principales se conservan en las tablas de la academia. */
public final class DatabaseSync {
    private final Map<Matricula, Long> matriculaIds = new IdentityHashMap<>();
    /** Quien esta dentro del programa. Null solo antes de iniciar sesion. */
    private AccesoService.Sesion sesion;
    private long revision;

    public DatabaseSync() {
        try {
            Database.initialize();
            try (Connection c = Database.open(); Statement s = c.createStatement()) {
                // Campos de presentación y módulos que el esquema original aún no representa.
                s.executeUpdate("CREATE TABLE IF NOT EXISTS ui_registros (tipo TEXT NOT NULL, clave TEXT NOT NULL, datos TEXT NOT NULL, PRIMARY KEY(tipo, clave))");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS ui_revision (id INTEGER PRIMARY KEY CHECK(id=1), version INTEGER NOT NULL)");
                s.executeUpdate("INSERT OR IGNORE INTO ui_revision VALUES(1,0)");
                s.executeUpdate("""
                        CREATE TRIGGER IF NOT EXISTS ui_matricula_sin_solapamiento_insert
                        BEFORE INSERT ON matriculas WHEN NEW.estado IN ('activa','pausada')
                        BEGIN
                          SELECT RAISE(ABORT,'El alumno ya tiene una matrícula para ese periodo. Usa renovar matrícula.')
                          WHERE EXISTS(SELECT 1 FROM matriculas m WHERE m.alumno_id=NEW.alumno_id
                            AND m.estado IN ('activa','pausada') AND m.fecha_inicio<=NEW.fecha_vencimiento
                            AND m.fecha_vencimiento>=NEW.fecha_inicio);
                        END
                        """);
                s.executeUpdate("""
                        CREATE TRIGGER IF NOT EXISTS ui_matricula_sin_solapamiento_update
                        BEFORE UPDATE OF alumno_id,fecha_inicio,fecha_vencimiento,estado ON matriculas
                        WHEN NEW.estado IN ('activa','pausada')
                        BEGIN
                          SELECT RAISE(ABORT,'El alumno ya tiene una matrícula para ese periodo. Revisa sus fechas.')
                          WHERE EXISTS(SELECT 1 FROM matriculas m WHERE m.alumno_id=NEW.alumno_id AND m.id<>NEW.id
                            AND m.estado IN ('activa','pausada') AND m.fecha_inicio<=NEW.fecha_vencimiento
                            AND m.fecha_vencimiento>=NEW.fecha_inicio);
                        END
                        """);
                try (ResultSet r = s.executeQuery("SELECT version FROM ui_revision WHERE id=1")) {
                    revision = r.getLong(1);
                }
            }
        } catch (Exception e) {
            throw error(e);
        }
    }

    @FunctionalInterface
    interface Trabajo { void ejecutar(Connection c) throws Exception; }

    void sesion(AccesoService.Sesion nueva) { this.sesion = nueva; }

    AccesoService.Sesion sesion() { return sesion; }

    // ── Clases del horario ──────────────────────────────────────────────
    // Una fila por clase y dia, con su clave al instructor. Antes vivian en la
    // tabla de apoyo como un bloque de texto: sin restricciones, sin clave
    // foranea y sin poder consultarlas con SQL.

    private static final String[] DIAS = {"Lunes","Martes","Miercoles","Jueves","Viernes","Sabado","Domingo"};

    /** La tabla exige HH:MM:SS (lo vigila un disparador) y la interfaz maneja
     *  HH:MM: se traduce en los dos sentidos en un solo sitio. */
    private static String horaDeTabla(String hhmm) {
        if (hhmm == null) return null;
        return hhmm.length() == 5 ? hhmm + ":00" : hhmm;
    }
    private static String horaDePantalla(String hhmmss) {
        if (hhmmss == null) return null;
        return hhmmss.length() >= 5 ? hhmmss.substring(0, 5) : hhmmss;
    }

    /** Cuantos alumnos hay asignados a cada clase. Se cuenta; antes el numero
     *  se arrastraba a mano en el propio registro de la clase y nunca cuadraba
     *  con los alumnos de verdad. */
    Map<String, Integer> ocupacionPorClase() {
        Map<String, Integer> cuenta = new HashMap<>();
        try (Connection c = Database.open();
             PreparedStatement p = preparar(c,
                     "SELECT datos FROM ui_registros WHERE tipo LIKE ?", "horario:%");
             ResultSet r = p.executeQuery()) {
            while (r.next()) {
                HorarioAlumnoItem item = decodificar(r.getString(1), HorarioAlumnoItem.class);
                if (item.claseId() != null && !item.claseId().isBlank()) {
                    cuenta.merge(item.claseId(), 1, Integer::sum);
                }
            }
        } catch (Exception e) { throw error(e); }
        return cuenta;
    }

    List<ClaseProgramada> clases() {
        Map<String, List<Integer>> dias = new LinkedHashMap<>();
        Map<String, ClaseProgramada> base = new LinkedHashMap<>();
        try (Connection c = Database.open(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT h.clase_id,h.nombre_clase,i.nombre AS instructor,"
                     + "h.dia_semana,h.hora_inicio,h.hora_fin,h.capacidad,h.sala"
                     + " FROM horarios h JOIN instructores i ON i.id=h.instructor_id"
                     + " WHERE h.activo=1 AND h.clase_id IS NOT NULL ORDER BY h.clase_id,h.dia_semana")) {
            while (r.next()) {
                String id = r.getString("clase_id");
                dias.computeIfAbsent(id, k -> new ArrayList<>()).add(r.getInt("dia_semana"));
                base.putIfAbsent(id, new ClaseProgramada(id, texto(r.getString("nombre_clase")),
                        texto(r.getString("instructor")), List.of(),
                        horaDePantalla(r.getString("hora_inicio")),
                        horaDePantalla(r.getString("hora_fin")),
                        r.getInt("capacidad"), 0, texto(r.getString("sala"))));
            }
        } catch (Exception e) { throw error(e); }
        Map<String, Integer> ocupacion = ocupacionPorClase();
        List<ClaseProgramada> salida = new ArrayList<>();
        for (var entrada : base.entrySet()) {
            ClaseProgramada c = entrada.getValue();
            List<String> nombres = dias.get(entrada.getKey()).stream()
                    .map(d -> d >= 1 && d <= 7 ? DIAS[d - 1] : "Lunes").toList();
            salida.add(new ClaseProgramada(c.id(), c.disciplina(), c.instructor(), nombres,
                    c.horaInicio(), c.horaFin(), c.cupoMaximo(),
                    ocupacion.getOrDefault(c.id(), 0), c.sala()));
        }
        return salida;
    }

    void guardarClase(Connection c, ClaseProgramada clase) throws Exception {
        Long instructor = null;
        try (PreparedStatement p = preparar(c, "SELECT id FROM instructores WHERE nombre=?", clase.instructor());
             ResultSet r = p.executeQuery()) {
            if (r.next()) instructor = r.getLong(1);
        }
        if (instructor == null) {
            throw new IllegalArgumentException("No se encontró al instructor " + clase.instructor() + ".");
        }
        // Dos clases no pueden ocupar la misma sala el mismo dia a horas que se
        // pisen. Se comprueba antes de borrar nada, para no dejar la clase a
        // medio guardar si choca.
        for (String dia : clase.dias()) {
            int numero = DatosDemo.diaSemana(dia);
            if (numero == 0) continue;
            try (PreparedStatement p = preparar(c,
                    "SELECT nombre_clase FROM horarios WHERE activo=1 AND sala=? AND dia_semana=?"
                            + " AND coalesce(clase_id,'')<>? AND hora_inicio<? AND hora_fin>?",
                    clase.sala(), numero, clase.id(),
                    horaDeTabla(clase.horaFin()), horaDeTabla(clase.horaInicio()));
                 ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException("La sala " + clase.sala() + " ya está ocupada el "
                            + dia + " a esa hora por " + r.getString(1) + ".");
                }
            }
            // Tampoco el instructor puede estar en dos clases a la vez. La
            // regla de la sala no lo cubre: en dos salas distintas el choque
            // de salas no salta y quedaba la misma persona en dos sitios.
            try (PreparedStatement p = preparar(c,
                    "SELECT nombre_clase, sala FROM horarios WHERE activo=1 AND instructor_id=? AND dia_semana=?"
                            + " AND coalesce(clase_id,'')<>? AND hora_inicio<? AND hora_fin>?",
                    instructor, numero, clase.id(),
                    horaDeTabla(clase.horaFin()), horaDeTabla(clase.horaInicio()));
                 ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException(clase.instructor() + " ya tiene clase el " + dia
                            + " a esa hora: " + r.getString(1) + " en " + r.getString(2) + ".");
                }
            }
        }
        // Se reescribe entera: cambiar los dias de una clase es quitar filas y
        // poner otras, no actualizar las que haya.
        cambio(c, "DELETE FROM horarios WHERE clase_id=?", clase.id());
        for (String dia : clase.dias()) {
            int numero = DatosDemo.diaSemana(dia);
            if (numero == 0) continue;
            cambio(c, "INSERT INTO horarios(instructor_id,nombre_clase,dia_semana,hora_inicio,"
                    + "hora_fin,capacidad,clase_id,sala) VALUES(?,?,?,?,?,?,?,?)",
                    instructor, clase.disciplina(), numero, horaDeTabla(clase.horaInicio()),
                    horaDeTabla(clase.horaFin()), clase.cupoMaximo(), clase.id(), clase.sala());
        }
    }

    void eliminarClase(Connection c, String claseId) throws Exception {
        cambio(c, "DELETE FROM horarios WHERE clase_id=?", claseId);
    }

    /** Datos de la academia. Viven en la base, no en memoria: si no, cambiar
     *  el RUC o la direccion se perdia al cerrar el programa y la nota de venta
     *  seguia saliendo con los datos viejos. */
    Academia academia() {
        try (Connection c = Database.open(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT nombre,ruc,direccion,telefono,email,moneda FROM academia WHERE id=1")) {
            if (!r.next()) return new Academia("", "", "", "", "", "PEN");
            return new Academia(texto(r.getString("nombre")), texto(r.getString("ruc")),
                    texto(r.getString("direccion")), texto(r.getString("telefono")),
                    texto(r.getString("email")), texto(r.getString("moneda")));
        } catch (Exception e) { throw error(e); }
    }

    void guardarAcademia(Connection c, Academia a) throws Exception {
        cambio(c, "UPDATE academia SET nombre=?,ruc=?,direccion=?,telefono=?,email=?,moneda=? WHERE id=1",
                a.nombre(), vacioEsNulo(a.ruc()), vacioEsNulo(a.direccion()), vacioEsNulo(a.telefono()),
                vacioEsNulo(a.email()), a.moneda());
    }

    private static String vacioEsNulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Valor de un parametro de la academia, o el de reserva si no esta. */
    int parametro(String clave, int porDefecto) {
        try (Connection c = Database.open();
             PreparedStatement p = preparar(c, "SELECT valor FROM parametros WHERE clave=?", clave);
             ResultSet r = p.executeQuery()) {
            if (!r.next()) return porDefecto;
            return Integer.parseInt(r.getString(1).trim());
        } catch (Exception e) { return porDefecto; }
    }

    /** Caja abierta, o null si no hay ninguna. */
    Long cajaAbierta() {
        try (Connection c = Database.open(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id FROM cajas WHERE cierre IS NULL ORDER BY id DESC LIMIT 1")) {
            return r.next() ? r.getLong(1) : null;
        } catch (Exception e) { throw error(e); }
    }

    /** Nombre de la operacion para la auditoria, sacado de quien llamo.
     *  Se deduce de la pila en vez de pedirlo en cada llamada: una etiqueta que
     *  se pasa a mano en veinticinco sitios se queda vieja al primer cambio de
     *  nombre, y esta no puede mentir sobre quien llamo. */
    private static String operacion() {
        for (StackTraceElement marco : Thread.currentThread().getStackTrace()) {
            if (marco.getClassName().endsWith("DatosDemo") && !marco.getMethodName().startsWith("lambda")) {
                return "interfaz." + marco.getMethodName();
            }
        }
        return "interfaz.escribir";
    }

    synchronized void escribir(Trabajo trabajo) {
        // La puerta va AQUI, no en los botones: por este metodo pasan todas las
        // escrituras de la interfaz, y un boton desactivado no cierra nada.
        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión iniciada. Vuelve a entrar al programa.");
        }
        sesion.exigir(AccesoService.Rol.OPERADOR);
        try (Connection c = Database.open()) {
            c.setAutoCommit(false);
            try {
                int filas = cambio(c, "UPDATE ui_revision SET version=version+1 WHERE id=1 AND version=?", revision);
                if (filas != 1) throw new SQLException("Los datos cambiaron en otra ventana. Presiona F5 para actualizarlos y vuelve a intentar.");
                trabajo.ejecutar(c);
                // El apunte va dentro de la transaccion: si el trabajo se
                // deshace, el rastro se deshace con el y no queda una huella
                // de algo que no llego a pasar.
                cambio(c, "INSERT INTO auditoria(usuario_id,operacion) VALUES(?,?)",
                        sesion.usuario(), operacion());
                c.commit();
                revision++;
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw error(e);
        }
    }

    /** Una regla de negocio no es un fallo de almacenamiento. Envolverla hacia
     *  arriba hacia que la administradora leyera «No se pudieron leer o guardar
     *  los datos en /…/academia.db» cuando lo unico que pasaba era que la sala
     *  estaba ocupada; y la ruta del fichero es cosa interna, va al registro. */
    private static RuntimeException error(Exception e) {
        if (e instanceof IllegalArgumentException regla) return regla;
        if (e instanceof IllegalStateException estado && e.getCause() == null) return estado;
        System.err.println("[datos] fallo sobre " + Database.FILE + ": " + e);
        return new IllegalStateException("No se pudieron leer o guardar los datos. " + e.getMessage(), e);
    }

    static int cambio(Connection c, String sql, Object... valores) throws SQLException {
        try (PreparedStatement p = preparar(c, sql, valores)) { return p.executeUpdate(); }
    }

    private static PreparedStatement preparar(Connection c, String sql, Object... valores) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i = 0; i < valores.length; i++) p.setObject(i + 1, valores[i]);
        return p;
    }

    private static long id(Connection c, String sql, Object... valores) throws SQLException {
        try (PreparedStatement p = preparar(c, sql, valores); ResultSet r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("No se encontró el registro relacionado.");
            return r.getLong(1);
        }
    }

    private static final String ALUMNO_ELIMINADO = """
            EXISTS (SELECT 1 FROM ui_registros u
                    WHERE u.tipo='alumno_eliminado' AND u.clave=CAST(a.estudiante_id AS TEXT))
            """;
    private static final String FECHA_PAGO_LIMA = """
            CASE WHEN length(p.fecha)=10 THEN date(p.fecha) ELSE date(p.fecha,'-5 hours') END
            """;

    private static long alumnoId(Connection c, String codigo) throws SQLException {
        return id(c, "SELECT a.estudiante_id FROM alumnos a WHERE a.codigo=? AND NOT " + ALUMNO_ELIMINADO, codigo);
    }

    List<DatosDemo.PagoAnulable> pagosAnulables(String codigo, LocalDate hoy) {
        try (Connection c = Database.open(); PreparedStatement p = preparar(c, """
                SELECT p.id,p.referencia,p.monto_centimos,%s AS fecha_lima
                FROM pagos p JOIN matriculas m ON m.id=p.matricula_id
                WHERE m.alumno_id=? AND p.estado='confirmado' AND %s BETWEEN ? AND ?
                ORDER BY fecha_lima DESC,p.id DESC
                """.formatted(FECHA_PAGO_LIMA, FECHA_PAGO_LIMA), alumnoId(c, codigo), hoy.minusDays(3), hoy);
             ResultSet r = p.executeQuery()) {
            List<DatosDemo.PagoAnulable> pagos = new ArrayList<>();
            while (r.next()) {
                pagos.add(new DatosDemo.PagoAnulable(r.getLong("id"), texto(r.getString("referencia")),
                        dinero(r.getLong("monto_centimos")), fecha(r.getString("fecha_lima"))));
            }
            return pagos;
        } catch (Exception e) { throw error(e); }
    }

    static void eliminarAlumno(Connection c, String codigo, Set<Long> pagosAAnular, LocalDate hoy) throws Exception {
        long alumno = alumnoId(c, codigo);
        for (long pago : pagosAAnular) {
            int anulados = cambio(c, """
                    UPDATE pagos AS p SET estado='anulado'
                    WHERE p.id=? AND p.estado='confirmado' AND %s BETWEEN ? AND ?
                    AND p.matricula_id IN (SELECT id FROM matriculas WHERE alumno_id=?)
                    """.formatted(FECHA_PAGO_LIMA), pago, hoy.minusDays(3), hoy, alumno);
            if (anulados != 1) {
                throw new IllegalArgumentException("Un pago seleccionado ya no se puede anular. Revisa su estado y fecha.");
            }
            if (id(c, "SELECT count(*) FROM movimientos_caja WHERE pago_id=?", pago) > 0) {
                int devoluciones = cambio(c, """
                        INSERT INTO movimientos_caja(caja_id,tipo,concepto,monto_centimos,metodo)
                        SELECT c.id,'egreso','Devolución del pago ' || p.id,p.monto_centimos,p.metodo
                        FROM pagos p JOIN cajas c ON c.cierre IS NULL WHERE p.id=?
                        """, pago);
                if (devoluciones != 1) {
                    throw new IllegalArgumentException("Abre una caja para registrar la devolución del pago seleccionado.");
                }
            }
            cambio(c, "UPDATE comprobantes SET estado='anulado' WHERE pago_id=?", pago);
        }
        long movimientos = id(c, """
                SELECT
                  (SELECT count(*) FROM pagos p JOIN matriculas m ON m.id=p.matricula_id WHERE m.alumno_id=?) +
                  (SELECT count(*) FROM asistencias a JOIN matriculas m ON m.id=a.matricula_id WHERE m.alumno_id=?) +
                  (SELECT count(*) FROM congelaciones g JOIN matriculas m ON m.id=g.matricula_id WHERE m.alumno_id=?) +
                  (SELECT count(*) FROM mediciones_peso WHERE alumno_id=?) +
                  (SELECT count(*) FROM historial_alumnos WHERE alumno_id=?) +
                  (SELECT count(*) FROM participantes_sorteo WHERE alumno_id=?) +
                  (SELECT count(*) FROM matriculas WHERE renovacion_de IN (SELECT id FROM matriculas WHERE alumno_id=?)
                    AND alumno_id<>?)
                """, alumno, alumno, alumno, alumno, alumno, alumno, alumno, alumno);
        cambio(c, "DELETE FROM ui_registros WHERE tipo=?", "horario:" + codigo);
        if (movimientos > 0) {
            cambio(c, "UPDATE matriculas SET estado='cancelada' WHERE alumno_id=? AND estado IN ('activa','pausada')", alumno);
            cambio(c, "INSERT INTO ui_registros(tipo,clave,datos) VALUES('alumno_eliminado',?,?)",
                    Long.toString(alumno), hoy.toString());
            cambio(c, "UPDATE alumnos SET estado='retirado',dni=NULL WHERE estudiante_id=?", alumno);
            return;
        }
        cambio(c, "DELETE FROM ui_registros WHERE tipo='matricula' AND clave IN (SELECT CAST(id AS TEXT) FROM matriculas WHERE alumno_id=?)", alumno);
        cambio(c, "DELETE FROM ui_registros WHERE tipo='alumno' AND clave=?", Long.toString(alumno));
        cambio(c, "UPDATE matriculas SET renovacion_de=NULL WHERE alumno_id=?", alumno);
        cambio(c, "DELETE FROM matriculas WHERE alumno_id=?", alumno);
        if (cambio(c, "DELETE FROM alumnos WHERE estudiante_id=?", alumno) != 1) throw new SQLException("El registro del alumno cambió. Actualiza la lista.");
        cambio(c, "DELETE FROM estudiantes WHERE id=?", alumno);
    }

    private static long centimos(BigDecimal monto) { return monto.movePointRight(2).longValueExact(); }
    private static BigDecimal dinero(long monto) { return BigDecimal.valueOf(monto, 2); }
    private static LocalDate fecha(String s) { return s == null || s.isBlank() ? null : LocalDate.parse(s.substring(0, 10)); }
    private static String texto(String s) { return s == null ? "" : s; }

    // Properties permite conservar los campos de los records sin dependencias ni serialización binaria.
    private static String codificar(Record valor) throws Exception {
        Properties propiedades = new Properties();
        for (RecordComponent campo : valor.getClass().getRecordComponents()) {
            Object dato = campo.getAccessor().invoke(valor);
            if (dato == null) continue;
            if (dato instanceof List<?> lista) {
                propiedades.setProperty(campo.getName() + ".size", Integer.toString(lista.size()));
                for (int i = 0; i < lista.size(); i++) propiedades.setProperty(campo.getName() + "." + i, lista.get(i).toString());
            } else propiedades.setProperty(campo.getName(), dato.toString());
        }
        StringWriter w = new StringWriter();
        propiedades.store(w, null);
        return w.toString();
    }

    private static <T extends Record> T decodificar(String dato, Class<T> tipo) throws Exception {
        Properties p = new Properties();
        p.load(new StringReader(dato));
        RecordComponent[] campos = tipo.getRecordComponents();
        Class<?>[] tipos = new Class<?>[campos.length];
        Object[] valores = new Object[campos.length];
        for (int i = 0; i < campos.length; i++) {
            String nombre = campos[i].getName();
            Class<?> t = tipos[i] = campos[i].getType();
            String v = p.getProperty(nombre);
            if (t == List.class) {
                List<String> lista = new ArrayList<>();
                for (int j = 0; j < Integer.parseInt(p.getProperty(nombre + ".size", "0")); j++) lista.add(p.getProperty(nombre + "." + j));
                valores[i] = List.copyOf(lista);
            } else if (t == int.class) valores[i] = Integer.parseInt(v);
            else if (t == boolean.class) valores[i] = Boolean.parseBoolean(v);
            else if (v == null) valores[i] = null;
            else if (t == LocalDate.class) valores[i] = LocalDate.parse(v);
            else if (t == BigDecimal.class) valores[i] = new BigDecimal(v);
            else valores[i] = v;
        }
        var constructor = tipo.getDeclaredConstructor(tipos);
        constructor.setAccessible(true);
        return constructor.newInstance(valores);
    }

    static void detalle(Connection c, String tipo, String clave, Record valor) throws Exception {
        cambio(c, "INSERT INTO ui_registros(tipo,clave,datos) VALUES(?,?,?) ON CONFLICT(tipo,clave) DO UPDATE SET datos=excluded.datos", tipo, clave, codificar(valor));
    }

    private static <T extends Record> T detalle(Connection c, String tipo, String clave, Class<T> clase, T defecto) throws Exception {
        try (PreparedStatement p = preparar(c, "SELECT datos FROM ui_registros WHERE tipo=? AND clave=?", tipo, clave); ResultSet r = p.executeQuery()) {
            return r.next() ? decodificar(r.getString(1), clase) : defecto;
        }
    }

    <T extends Record> List<T> registros(String tipo, Class<T> clase) {
        try (Connection c = Database.open(); PreparedStatement p = preparar(c, "SELECT datos FROM ui_registros WHERE tipo=? ORDER BY rowid DESC", tipo); ResultSet r = p.executeQuery()) {
            List<T> lista = new ArrayList<>();
            while (r.next()) lista.add(decodificar(r.getString(1), clase));
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    void guardarRegistro(String tipo, String clave, Record valor) { escribir(c -> detalle(c, tipo, clave, valor)); }
    void eliminarRegistro(String tipo, String clave) { escribir(c -> cambio(c, "DELETE FROM ui_registros WHERE tipo=? AND clave=?", tipo, clave)); }

    List<Alumno> alumnos() {
        try (Connection c = Database.open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(
                "SELECT a.*,e.nombre,e.telefono,e.email FROM alumnos a JOIN estudiantes e ON e.id=a.estudiante_id WHERE NOT "
                        + ALUMNO_ELIMINADO + " ORDER BY a.estudiante_id DESC")) {
            List<Alumno> lista = new ArrayList<>();
            while (r.next()) {
                String nombre = r.getString("nombre");
                Alumno anterior = detalle(c, "alumno", r.getString("estudiante_id"), Alumno.class, null);
                String nombres = anterior == null ? nombre : anterior.nombres();
                String apellidos = anterior == null ? "" : anterior.apellidos();
                String estado = "activo".equals(r.getString("estado")) ? "Activo" : "Inactivo";
                lista.add(new Alumno(r.getString("codigo"), texto(r.getString("dni")), nombres, apellidos, texto(r.getString("telefono")), texto(r.getString("email")), fecha(r.getString("fecha_nacimiento")), estado));
            }
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    Set<String> codigosAlumnos() {
        try (Connection c = Database.open(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT codigo FROM alumnos")) {
            Set<String> codigos = new HashSet<>();
            while (r.next()) codigos.add(r.getString(1));
            return codigos;
        } catch (Exception e) { throw error(e); }
    }

    void guardarAlumno(Connection c, Alumno a) throws Exception {
        Long existente = null;
        try (PreparedStatement p = preparar(c, "SELECT estudiante_id FROM alumnos WHERE codigo=?", a.codigo()); ResultSet r = p.executeQuery()) {
            if (r.next()) existente = r.getLong(1);
        }
        long alumno;
        if (existente == null) {
            alumno = id(c, "INSERT INTO estudiantes(nombre,email,telefono) VALUES(?,?,?) RETURNING id", a.nombreCompleto().trim(), a.correo(), a.telefono());
            cambio(c, "INSERT INTO alumnos(estudiante_id,codigo,dni,fecha_nacimiento,estado) VALUES(?,?,?,?,?)", alumno, a.codigo(), a.dni().isBlank() ? null : a.dni(), a.fechaNacimiento(), "Activo".equalsIgnoreCase(a.estado()) ? "activo" : "inactivo");
        } else {
            alumno = alumnoId(c, a.codigo());
            cambio(c, "UPDATE estudiantes SET nombre=?,email=?,telefono=? WHERE id=?", a.nombreCompleto().trim(), a.correo(), a.telefono(), alumno);
            cambio(c, "UPDATE alumnos SET dni=?,fecha_nacimiento=?,estado=? WHERE estudiante_id=?", a.dni().isBlank() ? null : a.dni(), a.fechaNacimiento(), "Activo".equalsIgnoreCase(a.estado()) ? "activo" : "inactivo", alumno);
        }
        detalle(c, "alumno", Long.toString(alumno), a);
    }

    List<Matricula> matriculas() {
        try (Connection c = Database.open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(
                "SELECT m.*,a.codigo,a.dni,e.nombre,p.nombre AS plan_nombre,MAX(0,m.precio_centimos-COALESCE((SELECT SUM(monto_centimos) FROM pagos WHERE matricula_id=m.id AND estado='confirmado'),0)) AS saldo FROM matriculas m JOIN alumnos a ON a.estudiante_id=m.alumno_id JOIN estudiantes e ON e.id=m.alumno_id JOIN planes p ON p.id=m.plan_id WHERE NOT "
                        + ALUMNO_ELIMINADO + " ORDER BY m.id DESC")) {
            List<Matricula> lista = new ArrayList<>();
            matriculaIds.clear();
            while (r.next()) {
                long id = r.getLong("id");
                Matricula extra = detalle(c, "matricula", Long.toString(id), Matricula.class, null);
                String estado = switch (r.getString("estado")) {
                    case "pausada" -> "Congelada";
                    case "cancelada" -> "Cancelada";
                    case "vencida" -> "Vencida";
                    default -> r.getLong("saldo") > 0 ? "Pendiente" : "Activa";
                };
                LocalDate fin = fecha(r.getString("fecha_vencimiento"));
                if (!"Congelada".equals(estado) && !"Cancelada".equals(estado) && fin.isBefore(LocalDate.now())) estado = "Vencida";
                Matricula m = new Matricula(r.getString("codigo"), r.getString("nombre"), texto(r.getString("dni")), extra == null ? r.getString("plan_nombre") : extra.tipoPlan(), extra == null ? r.getString("plan_nombre") : extra.planDetalle(), extra == null ? List.of() : extra.disciplinas(), fecha(r.getString("fecha_inicio")), fin, dinero(r.getLong("precio_centimos")), dinero(r.getLong("saldo")), estado, extra == null ? null : extra.instructorAsignado());
                lista.add(m);
                matriculaIds.put(m, id);
            }
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    long guardarMatricula(Connection c, Matricula anterior, Matricula m) throws Exception {
        String nombre = m.tipoPlan() == null || m.tipoPlan().isBlank() ? "Sin plan" : m.tipoPlan();
        cambio(c, "INSERT OR IGNORE INTO planes(nombre,modalidad,duracion_dias,precio_centimos) VALUES(?,'mensualidad',?,?)", nombre, Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(m.fechaInicio(), m.fechaFin())), centimos(m.precioTotal()));
        long plan = id(c, "SELECT id FROM planes WHERE nombre=?", nombre);
        String estado = switch (m.estado().toLowerCase(Locale.ROOT)) {
            case "congelada", "congelado", "pausada" -> "pausada";
            case "cancelada" -> "cancelada";
            case "vencida" -> "vencida";
            default -> "activa";
        };
        Long anteriorId = matriculaIds.get(anterior);
        long registro;
        if (anterior != null && anteriorId == null) throw new SQLException("La matrícula ya cambió. Vuelve a abrir su ficha.");
        if (anteriorId == null) {
            registro = id(c, "INSERT INTO matriculas(alumno_id,plan_id,fecha_inicio,fecha_vencimiento,precio_centimos,estado) VALUES(?,?,?,?,?,?) RETURNING id", alumnoId(c, m.codigo()), plan, m.fechaInicio(), m.fechaFin(), centimos(m.precioTotal()), estado);
        } else {
            registro = anteriorId;
            cambio(c, "UPDATE matriculas SET plan_id=?,fecha_inicio=?,fecha_vencimiento=?,precio_centimos=?,estado=? WHERE id=?", plan, m.fechaInicio(), m.fechaFin(), centimos(m.precioTotal()), estado, registro);
        }
        detalle(c, "matricula", Long.toString(registro), m);
        // El id tiene que quedar registrado AQUI. El mapa es por identidad, y
        // la matricula que el resto del programa maneja es este mismo objeto:
        // si no se apunta, la matricula recien creada no esta en el mapa y su
        // primer pago se pierde sin que nadie se entere.
        recordarMatricula(anterior, m, registro);
        return registro;
    }

    /** Pasa el identificador de una matricula al objeto que la sustituye en
     *  memoria. Sin esto, el segundo cobro al mismo alumno fallaba: al primero
     *  se le cambiaba el saldo creando un objeto nuevo que ya no estaba en el
     *  mapa. */
    void heredarMatricula(Matricula anterior, Matricula nueva) {
        Long id = matriculaIds.get(anterior);
        if (id != null) recordarMatricula(anterior, nueva, id);
    }

    void recordarMatricula(Matricula anterior, Matricula nueva, long id) {
        matriculaIds.remove(anterior);
        matriculaIds.put(nueva, id);
    }

    /** La pausa nace ABIERTA: el vencimiento no se mueve hasta reactivar, porque
     *  se corre por los dias que la pausa duro de verdad (RF-03). Moverlo por
     *  adelantado regala membresia a quien vuelve antes y se la quita a quien
     *  vuelve despues. */
    void congelar(Connection c, Matricula anterior, Matricula nueva, String motivo) throws Exception {
        long registro = guardarMatricula(c, anterior, nueva);
        cambio(c, "INSERT INTO congelaciones(matricula_id,fecha_inicio,motivo) VALUES(?,?,?)",
                registro, LocalDate.now(), motivo);
    }

    /** Dia en que empezo la pausa todavia abierta, o null si no hay ninguna. */
    LocalDate inicioDePausa(Matricula m) {
        Long id = matriculaIds.get(m);
        if (id == null) return null;
        try (Connection c = Database.open();
             PreparedStatement consulta = preparar(c,
                     "SELECT fecha_inicio FROM congelaciones WHERE matricula_id=? AND fecha_fin IS NULL"
                             + " ORDER BY id DESC LIMIT 1", id);
             ResultSet r = consulta.executeQuery()) {
            return r.next() ? LocalDate.parse(r.getString(1)) : null;
        } catch (Exception e) { throw error(e); }
    }

    void reactivar(Connection c, Matricula anterior, Matricula nueva, LocalDate hasta, long dias) throws Exception {
        long registro = guardarMatricula(c, anterior, nueva);
        cambio(c, "UPDATE congelaciones SET fecha_fin=?,dias_prorrogados=?"
                + " WHERE matricula_id=? AND fecha_fin IS NULL", hasta, dias, registro);
    }

    void renovarMatricula(Connection c, Matricula anterior, Matricula nueva) throws Exception {
        Long anteriorId = matriculaIds.get(anterior);
        if (anteriorId == null) throw new SQLException("Vuelve a abrir la ficha del alumno.");
        long nuevaId = guardarMatricula(c, null, nueva);
        cambio(c, "UPDATE matriculas SET renovacion_de=? WHERE id=?", anteriorId, nuevaId);
    }

    void guardarPago(Connection c, Matricula m, Pago p) throws Exception {
        Long matricula = matriculaIds.get(m);
        if (matricula == null) throw new SQLException("Vuelve a abrir la matrícula para registrar el pago.");
        String concepto = p.concepto().toLowerCase(Locale.ROOT);
        String conceptoSql = concepto.contains("sesion") ? "sesiones" : concepto.contains("matr") ? "matricula" : "mensualidad";
        String estado = switch (p.estado().toLowerCase(Locale.ROOT)) {
            case "pagado", "confirmado", "completado" -> "confirmado";
            case "anulado" -> "anulado";
            default -> "pendiente";
        };
        // El numero de la nota de venta se comprueba CONTRA LA BASE, no contra la
        // lista en memoria: la restriccion UNIQUE(serie,numero) es lo unico que
        // impide de verdad dos notas con el mismo numero.
        if (p.numeroBoleta() == null || p.numeroBoleta().isBlank()) {
            throw new IllegalArgumentException("El pago necesita el número de la nota de venta.");
        }
        int numero = numeroBoleta(p.numeroBoleta());
        if (numero <= 0) {
            throw new IllegalArgumentException("El número de la nota de venta debe tener la forma NV-000001.");
        }
        try (PreparedStatement consulta = preparar(c,
                "SELECT id FROM comprobantes WHERE serie=? AND numero=?", "NV", numero);
             ResultSet r = consulta.executeQuery()) {
            if (r.next()) {
                throw new IllegalArgumentException("Esa nota de venta ya está registrada. Revisa el listado de pagos.");
            }
        }
        long pago = id(c, "INSERT INTO pagos(matricula_id,concepto,monto_centimos,metodo,referencia,estado,fecha) VALUES(?,?,?,?,?,?,?) RETURNING id", matricula, conceptoSql, centimos(p.monto()), "Yape".equalsIgnoreCase(p.metodo()) ? "yape" : "efectivo", p.numeroBoleta(), estado, p.fecha());
        // Sin esta fila la anulacion no tenia nada que marcar: el UPDATE sobre
        // comprobantes tocaba cero filas y la nota seguia como si nada.
        cambio(c, "INSERT INTO comprobantes(pago_id,serie,numero,receptor_nombre,receptor_documento,total_centimos)"
                + " VALUES(?,'NV',?,?,?,?)", pago, numero, p.alumnoNombre(), m.alumnoDni(), centimos(p.monto()));
        // La caja es opcional para registrar cobros. Si hay una caja abierta,
        // también se registra el movimiento para conservar el arqueo; sin caja,
        // el pago y su comprobante se guardan normalmente.
        if ("confirmado".equals(estado)) {
            Long caja = cajaAbiertaEn(c);
            if (caja != null) {
                cambio(c, "INSERT INTO movimientos_caja(caja_id,tipo,concepto,monto_centimos,metodo,pago_id)"
                        + " VALUES(?,'ingreso',?,?,?,?)", caja, p.concepto(), centimos(p.monto()),
                        "Yape".equalsIgnoreCase(p.metodo()) ? "yape" : "efectivo", pago);
            }
        }
        detalle(c, "pago", Long.toString(pago), p);
    }

    /** Caja abierta dentro de una transaccion ya en curso. */
    private Long cajaAbiertaEn(Connection c) throws Exception {
        try (Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id FROM cajas WHERE cierre IS NULL ORDER BY id DESC LIMIT 1")) {
            return r.next() ? r.getLong(1) : null;
        }
    }

    /** Liquidacion del instructor y su egreso en la caja abierta.
     *  Una sola liquidacion por instructor y periodo, como dice la seccion
     *  4.1.3: la clave unica de la tabla lo garantiza. */
    void pagarInstructor(Connection c, String instructor, BigDecimal monto, LocalDate fecha, String metodo)
            throws Exception {
        Long caja = cajaAbiertaEn(c);
        if (caja == null) {
            throw new IllegalStateException("Abre la caja antes de pagar a un instructor.");
        }
        Long docente = null;
        try (PreparedStatement p = preparar(c, "SELECT id FROM instructores WHERE nombre=?", instructor);
             ResultSet r = p.executeQuery()) {
            if (r.next()) docente = r.getLong(1);
        }
        if (docente == null) throw new IllegalArgumentException("No se encontró al instructor " + instructor + ".");
        LocalDate desde = fecha.withDayOfMonth(1);
        LocalDate hasta = fecha.withDayOfMonth(fecha.lengthOfMonth());
        long liquidacion = id(c, "INSERT INTO remuneraciones(instructor_id,periodo_inicio,periodo_fin,"
                + "monto_centimos,estado) VALUES(?,?,?,?,'pagada') RETURNING id",
                docente, desde, hasta, centimos(monto));
        cambio(c, "INSERT INTO movimientos_caja(caja_id,tipo,concepto,monto_centimos,metodo,remuneracion_id)"
                + " VALUES(?,'egreso',?,?,?,?)", caja, "Pago a " + instructor, centimos(monto),
                "Yape".equalsIgnoreCase(metodo) ? "yape" : "efectivo", liquidacion);
    }

    List<Pago> pagos() {
        try (Connection c = Database.open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("""
                SELECT p.*,a.codigo,e.nombre,%s AS fecha_lima
                FROM pagos p JOIN matriculas m ON m.id=p.matricula_id JOIN alumnos a ON a.estudiante_id=m.alumno_id
                JOIN estudiantes e ON e.id=m.alumno_id ORDER BY p.id DESC
                """.formatted(FECHA_PAGO_LIMA))) {
            List<Pago> lista = new ArrayList<>();
            while (r.next()) {
                Pago extra = detalle(c, "pago", r.getString("id"), Pago.class, null);
                String estado = switch (r.getString("estado")) { case "confirmado" -> "Pagado"; case "anulado" -> "Anulado"; default -> "Pendiente"; };
                lista.add(new Pago(r.getString("codigo"), r.getString("nombre"), extra == null ? r.getString("concepto") : extra.concepto(), "yape".equals(r.getString("metodo")) ? "Yape" : "Efectivo", extra == null ? texto(r.getString("referencia")) : extra.numeroBoleta(), dinero(r.getLong("monto_centimos")), estado, fecha(r.getString("fecha_lima"))));
            }
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    static int numeroBoleta(String boleta) {
        if (boleta == null || !boleta.matches("NV-\\d+")) return 0;
        return Integer.parseInt(boleta.substring(5));
    }

    int siguienteBoleta() {
        return pagos().stream().mapToInt(p -> numeroBoleta(p.numeroBoleta())).max().orElse(0) + 1;
    }

    record InstructorLeido(Instructor instructor, String dni) {}

    List<InstructorLeido> instructores() {
        try (Connection c = Database.open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM instructores ORDER BY id")) {
            List<InstructorLeido> lista = new ArrayList<>();
            while (r.next()) {
                Instructor extra = detalle(c, "instructor", r.getString("id"), Instructor.class, null);
                String nombre = r.getString("nombre");
                String iniciales = Arrays.stream(nombre.trim().split("\\s+")).limit(2).map(t -> t.substring(0, 1)).reduce("", String::concat);
                var instructor = new Instructor(nombre, iniciales, extra == null ? List.of() : extra.disciplinas(),
                        texto(r.getString("telefono")), dinero(r.getLong("tarifa_hora_centimos")),
                        r.getBoolean("activo") ? "Activo" : "Inactivo");
                lista.add(new InstructorLeido(instructor, texto(r.getString("dni"))));
            }
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    void eliminarInstructor(Connection c, String nombre) throws Exception {
        long instructor;
        try (PreparedStatement p = preparar(c, "SELECT id FROM instructores WHERE nombre=?", nombre); ResultSet r = p.executeQuery()) {
            if (!r.next()) throw new IllegalArgumentException("El instructor ya no está disponible. Actualiza la lista.");
            instructor = r.getLong(1);
            if (r.next()) throw new IllegalArgumentException("Hay varios instructores con ese nombre. Revisa sus registros antes de eliminar.");
        }
        long referencias = id(c, """
                SELECT (SELECT count(*) FROM horarios WHERE instructor_id=?) +
                       (SELECT count(*) FROM asistencias_instructores WHERE instructor_id=?) +
                       (SELECT count(*) FROM remuneraciones WHERE instructor_id=?) +
                       (SELECT count(*) FROM ui_registros WHERE tipo=?)
                """, instructor, instructor, instructor, "liquidacion:" + nombre);
        if (referencias > 0) throw new IllegalArgumentException("El instructor tiene horarios, asistencias o liquidaciones vinculadas. Su registro debe conservarse para mantener el historial.");

        try (PreparedStatement p = preparar(c, "SELECT tipo,datos FROM ui_registros"); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                String tipo = r.getString("tipo");
                String datos = r.getString("datos");
                String asignado = null;
                if (tipo.equals("clase")) asignado = decodificar(datos, ClaseProgramada.class).instructor();
                else if (tipo.equals("matricula")) asignado = decodificar(datos, Matricula.class).instructor();
                else if (tipo.startsWith("horario:")) asignado = decodificar(datos, HorarioAlumnoItem.class).instructor();
                else if (tipo.equals("egreso")) asignado = decodificar(datos, Egreso.class).instructor();
                else if (tipo.startsWith("entrada-instructor:")) asignado = decodificar(datos, AsistenciaInstructor.class).instructor();
                else if (tipo.startsWith("salida-instructor:")) asignado = decodificar(datos, DatosDemo.SalidaInstructor.class).instructor();
                if (asignado != null && asignado.strip().equalsIgnoreCase(nombre.strip())) {
                    throw new IllegalArgumentException("El instructor tiene clases, matrículas, asistencias o pagos vinculados. Revisa las asignaciones y conserva los registros con historial.");
                }
            }
        }
        cambio(c, "DELETE FROM ui_registros WHERE tipo='instructor' AND clave=?", Long.toString(instructor));
        if (cambio(c, "DELETE FROM instructores WHERE id=?", instructor) != 1) throw new SQLException("No se pudo eliminar el instructor.");
    }

    void guardarInstructor(Connection c, Instructor i) throws Exception {
        Long anterior = null;
        try (PreparedStatement p = preparar(c, "SELECT id FROM instructores WHERE nombre=?", i.nombre()); ResultSet r = p.executeQuery()) { if (r.next()) anterior = r.getLong(1); }
        long registro;
        if (anterior == null) registro = id(c, "INSERT INTO instructores(nombre,telefono,tarifa_hora_centimos,activo) VALUES(?,?,?,?) RETURNING id", i.nombre(), i.telefono(), centimos(i.tarifaHora()), "Activo".equalsIgnoreCase(i.estado()) ? 1 : 0);
        else {
            registro = anterior;
            cambio(c, "UPDATE instructores SET telefono=?,tarifa_hora_centimos=?,activo=? WHERE id=?", i.telefono(), centimos(i.tarifaHora()), "Activo".equalsIgnoreCase(i.estado()) ? 1 : 0, registro);
        }
        detalle(c, "instructor", Long.toString(registro), i);
    }

    List<ControlPeso> pesos(String codigo) {
        try (Connection c = Database.open(); PreparedStatement p = preparar(c, "SELECT fecha,peso_kg FROM mediciones_peso WHERE alumno_id=? ORDER BY fecha DESC", alumnoId(c, codigo)); ResultSet r = p.executeQuery()) {
            List<ControlPeso> lista = new ArrayList<>();
            while (r.next()) lista.add(new ControlPeso(fecha(r.getString(1)), r.getBigDecimal(2)));
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    void guardarPeso(String codigo, ControlPeso p) {
        escribir(c -> cambio(c, "INSERT INTO mediciones_peso(alumno_id,fecha,peso_kg) VALUES(?,?,?) ON CONFLICT(alumno_id,fecha) DO UPDATE SET peso_kg=excluded.peso_kg", alumnoId(c, codigo), p.fecha(), p.pesoKg()));
    }

    List<AsistenciaHistorial> asistencias(String codigo) {
        try (Connection c = Database.open(); PreparedStatement p = preparar(c, "SELECT a.*,h.nombre_clase FROM asistencias a JOIN matriculas m ON m.id=a.matricula_id LEFT JOIN horarios h ON h.id=a.horario_id WHERE m.alumno_id=? ORDER BY a.fecha DESC,a.id DESC", alumnoId(c, codigo)); ResultSet r = p.executeQuery()) {
            List<AsistenciaHistorial> lista = new ArrayList<>();
            while (r.next()) lista.add(detalle(c, "asistencia", r.getString("id"), AsistenciaHistorial.class, new AsistenciaHistorial(fecha(r.getString("fecha")), texto(r.getString("nombre_clase")), "Asistió (" + r.getString("hora_ingreso") + ")")));
            return lista;
        } catch (Exception e) { throw error(e); }
    }

    void guardarAsistencia(String codigo, Matricula m, AsistenciaHistorial a, String hora) {
        escribir(c -> {
            Long matricula = matriculaIds.get(m);
            if (matricula == null) throw new IllegalArgumentException("El alumno necesita una matrícula vigente.");
            long registro = id(c, "INSERT INTO asistencias(matricula_id,fecha,hora_ingreso) VALUES(?,?,?) RETURNING id", matricula, a.fecha(), hora.length() == 5 ? hora + ":00" : hora);
            detalle(c, "asistencia", Long.toString(registro), a);
        });
    }
}

