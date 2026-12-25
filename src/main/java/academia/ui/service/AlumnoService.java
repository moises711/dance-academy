package academia.ui.service;

import academia.ui.model.Models.*;
import javafx.collections.ObservableList;

public interface AlumnoService {
    ObservableList<Alumno> getAlumnos();
    Alumno buscarPorCodigo(String codigo);
    Alumno buscarPorDni(String dni);
    void guardar(Alumno alumno);
    void actualizar(Alumno alumno);
    int getTotalAlumnos();
    int getActivos();
    int getAlumnosPorVencer();
    ObservableList<ControlPeso> getHistorialPeso(String codigoAlumno);
    void registrarPeso(String codigoAlumno, ControlPeso peso);
    ObservableList<AsistenciaHistorial> getHistorialAsistencia(String codigoAlumno);
}
