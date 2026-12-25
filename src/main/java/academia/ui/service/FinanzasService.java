package academia.ui.service;

import academia.ui.model.Models.Egreso;
import javafx.collections.ObservableList;
import java.math.BigDecimal;
import java.util.Map;

public interface FinanzasService {
    BigDecimal getTotalIngresos(String periodo);
    BigDecimal getTotalEgresos(String periodo);
    BigDecimal getBalanceNeto(String periodo);
    Map<String, double[]> getIngresosVsEgresosMensuales();
    Map<String, BigDecimal> getEgresosPorInstructor(String periodo);
    ObservableList<Egreso> getHistorialEgresos();
    void agregarEgreso(Egreso egreso);
}
