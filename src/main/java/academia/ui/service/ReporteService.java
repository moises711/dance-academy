package academia.ui.service;

import academia.ui.model.Models.FilaReporte;
import javafx.collections.ObservableList;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface ReporteService {
    ObservableList<FilaReporte> generarReporte(String tipo, LocalDate desde, LocalDate hasta);
    BigDecimal getTotalPeriodo(String tipo, LocalDate desde, LocalDate hasta);
}
