package academia.ui.service;

import academia.ui.model.Models.Pago;
import javafx.collections.ObservableList;

public interface PagoService {
    ObservableList<Pago> getPagos();
    void registrarPago(Pago pago);
    String generarSiguienteBoleta();
    ObservableList<Pago> getPagosAlumno(String codigoAlumno);
}
