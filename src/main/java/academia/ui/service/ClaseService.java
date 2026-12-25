package academia.ui.service;

import academia.ui.model.Models.ClaseProgramada;
import javafx.collections.ObservableList;

public interface ClaseService {
    ObservableList<ClaseProgramada> getClases();
    void guardar(ClaseProgramada clase);
    void eliminar(ClaseProgramada clase);
}
