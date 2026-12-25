package academia.ui.view;

import academia.ui.model.Models.AsistenciaHistorial;
import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.HorarioAlumnoItem;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class HorarioFicha {
    private static final Locale LOCALE = Locale.forLanguageTag("es-PE");
    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu", LOCALE)
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEE", LOCALE);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("H:mm[:ss]");
    private static final String SEPARADOR_FECHA = " · ";

    record Periodo(LocalDate inicio, LocalDate fin) {
        boolean seSuperponeCon(Periodo otro) {
            return !fin.isBefore(otro.inicio()) && !inicio.isAfter(otro.fin());
        }

        boolean incluye(LocalDate fecha) {
            return !fecha.isBefore(inicio) && !fecha.isAfter(fin);
        }
    }

    private HorarioFicha() {}

    static boolean puedeCambiarPlan(Matricula actual, Periodo nuevo, List<HorarioAlumnoItem> horarios,
                                    List<Matricula> historial, List<AsistenciaHistorial> asistencias) {
        if (!"Activa".equals(actual.estado()) && !"Pendiente".equals(actual.estado())) return false;
        var vigente = new Periodo(actual.fechaInicio(), actual.fechaFin());
        return vigente.seSuperponeCon(nuevo)
                && asistencias.stream().noneMatch(a -> vigente.incluye(a.fecha()))
                && horarios.stream().noneMatch(h -> {
                    Periodo asignado = periodoDe(h, horarios, historial);
                    return asignado == null || vigente.seSuperponeCon(asignado);
                });
    }

    static Matricula otraMatriculaEn(Matricula actual, Periodo nuevo, List<Matricula> historial) {
        return historial.stream()
                .filter(m -> m != actual && !"Cancelada".equals(m.estado()))
                .filter(m -> m.fechaInicio() != null && m.fechaFin() != null)
                .filter(m -> nuevo.seSuperponeCon(new Periodo(m.fechaInicio(), m.fechaFin())))
                .findFirst().orElse(null);
    }

    static boolean tieneClase(ClaseProgramada turno, LocalDate fecha) {
        return turno.dias().stream().anyMatch(d -> DatosDemo.diaSemana(d.strip()) == fecha.getDayOfWeek().getValue());
    }

    static String mostrarDias(ClaseProgramada turno, Periodo periodo, boolean unDia) {
        String dias = unDia ? DIA.format(periodo.inicio()).toUpperCase(LOCALE) : String.join(", ", turno.dias());
        return conFechas(dias, periodo);
    }

    private static String conFechas(String dias, Periodo periodo) {
        String inicio = FECHA.format(periodo.inicio());
        return dias + SEPARADOR_FECHA + (periodo.inicio().equals(periodo.fin())
                ? inicio : inicio + " al " + FECHA.format(periodo.fin()));
    }

    static String mostrarDias(HorarioAlumnoItem horario, Periodo periodo) {
        if (periodo == null) {
            return esUnDia(horario.plan()) ? "Fecha sin registrar" : horario.dias();
        }
        String dias = esUnDia(horario.plan()) ? DIA.format(periodo.inicio()).toUpperCase(LOCALE)
                : diasSemanales(horario);
        return conFechas(dias, periodo);
    }

    static Periodo periodoDe(HorarioAlumnoItem horario, List<HorarioAlumnoItem> horarios, List<Matricula> historial) {
        Periodo registrado = periodoRegistrado(horario);
        if (registrado != null) return registrado;
        if (horario.plan() == null || horario.disciplina() == null || horario.instructor() == null) return null;

        // Los horarios anteriores no guardaban fechas. Recuperarlas solo cuando se pueda
        // identificar una única vigencia para esta asignación.
        var similares = horarios.stream()
                .filter(h -> horario.plan().equalsIgnoreCase(h.plan())
                        && horario.disciplina().equalsIgnoreCase(h.disciplina())
                        && horario.instructor().equalsIgnoreCase(h.instructor()))
                .toList();
        if (similares.stream().filter(h -> periodoRegistrado(h) == null).count() != 1) return null;

        List<Periodo> periodos = historial.stream()
                .filter(m -> horario.plan().equalsIgnoreCase(m.planDetalle())
                        && horario.instructor().equalsIgnoreCase(m.instructorAsignado())
                        && m.disciplinas().stream().anyMatch(horario.disciplina()::equalsIgnoreCase)
                        && m.fechaInicio() != null && m.fechaFin() != null)
                .map(m -> new Periodo(m.fechaInicio(), esUnDia(horario.plan()) ? m.fechaInicio() : m.fechaFin()))
                .filter(p -> similares.stream().noneMatch(h -> p.equals(periodoRegistrado(h))))
                .distinct().toList();
        return periodos.size() == 1 ? periodos.getFirst() : null;
    }

    private static Periodo periodoRegistrado(HorarioAlumnoItem horario) {
        if (horario.dias() == null) return null;
        String[] partes = horario.dias().split(SEPARADOR_FECHA, 2);
        if (partes.length < 2) return null;
        String[] fechas = partes[1].split(" al ", 2);
        try {
            LocalDate inicio = LocalDate.parse(fechas[0], FECHA);
            LocalDate fin = fechas.length == 1 ? inicio : LocalDate.parse(fechas[1], FECHA);
            return fin.isBefore(inicio) ? null : new Periodo(inicio, fin);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    static LocalDate fechaDeCruce(HorarioAlumnoItem horario, Periodo anterior,
                                  ClaseProgramada turno, Periodo nuevo) {
        if (anterior == null || horario.dias() == null || !horasCoinciden(horario.horario(), turno)) return null;
        LocalDate desde = nuevo.inicio().isAfter(anterior.inicio()) ? nuevo.inicio() : anterior.inicio();
        LocalDate hasta = nuevo.fin().isBefore(anterior.fin()) ? nuevo.fin() : anterior.fin();
        if (hasta.isBefore(desde)) return null;

        Set<DayOfWeek> diasAnteriores = diasDelPeriodo(anterior,
                Arrays.asList(diasSemanales(horario).split(",")));
        Set<DayOfWeek> diasNuevos = diasDelPeriodo(nuevo, turno.dias());
        return diasNuevos.stream().filter(diasAnteriores::contains)
                .map(dia -> desde.with(TemporalAdjusters.nextOrSame(dia)))
                .filter(fecha -> !fecha.isAfter(hasta))
                .min(LocalDate::compareTo).orElse(null);
    }

    private static String diasSemanales(HorarioAlumnoItem horario) {
        return horario.dias() == null ? "" : horario.dias().split(SEPARADOR_FECHA, 2)[0];
    }

    private static Set<DayOfWeek> diasDelPeriodo(Periodo periodo, List<String> dias) {
        if (periodo.inicio().equals(periodo.fin())) return Set.of(periodo.inicio().getDayOfWeek());
        return dias.stream().map(d -> DatosDemo.diaSemana(d.strip())).filter(d -> d > 0)
                .map(DayOfWeek::of).collect(Collectors.toSet());
    }

    private static boolean horasCoinciden(String horario, ClaseProgramada turno) {
        if (horario == null) return false;
        String[] horas = horario.split("\\s*[-–—]\\s*", 2);
        if (horas.length < 2) return false;
        try {
            return LocalTime.parse(horas[0].strip(), HORA).isBefore(LocalTime.parse(turno.horaFin(), HORA))
                    && LocalTime.parse(turno.horaInicio(), HORA).isBefore(LocalTime.parse(horas[1].strip(), HORA));
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    static boolean esUnDia(String plan) {
        return "Solo un día".equalsIgnoreCase(plan) || "Un día".equalsIgnoreCase(plan);
    }
}
