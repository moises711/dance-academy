package academia.ui.service;

import academia.ui.model.Models.ParticipanteSorteo;
import academia.ui.model.Models.HistorialSorteo;
import javafx.collections.ObservableList;

public interface SorteoService {
    ObservableList<ParticipanteSorteo> getParticipantes();
    ObservableList<HistorialSorteo> getHistorial();
    ParticipanteSorteo sortear(String tipoBeneficio, String descripcionPremio);
}
