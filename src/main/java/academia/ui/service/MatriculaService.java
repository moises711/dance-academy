package academia.ui.service;

import academia.ui.model.Models.Matricula;
import javafx.collections.ObservableList;

public interface MatriculaService {
    ObservableList<Matricula> getMatriculas();
    void registrarMatricula(Matricula matricula);
    /** @param dias duracion prevista de la pausa; el vencimiento se corre al reactivar. */
    void congelarMatricula(Matricula matricula, int dias, String motivo);
    void retomarMatricula(Matricula matricula);
    int getActivas();
    int getCongeladas();
    int getMatriculasPorVencer();
}
