package academia.ui.service;

import academia.ui.model.Models.AsistenciaAlumno;
import academia.ui.model.Models.AsistenciaInstructor;
import javafx.collections.ObservableList;
import java.time.LocalDate;

public interface AsistenciaService {
    ObservableList<AsistenciaAlumno> getAsistenciasAlumnos(LocalDate fecha, String clase);
    ObservableList<AsistenciaInstructor> getAsistenciasInstructores(LocalDate fecha);
    boolean marcarAsistenciaAlumno(String codigo, LocalDate fecha);
    default boolean marcarAsistenciaAlumno(String codigo, LocalDate fecha, String clase) {
        return marcarAsistenciaAlumno(codigo, fecha);
    }
    void marcarEntradaInstructor(String instructor, String clase, LocalDate fecha);
}
