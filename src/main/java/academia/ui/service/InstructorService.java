package academia.ui.service;

import academia.ui.model.Models.Instructor;
import academia.ui.model.Models.DetalleLiquidacion;
import javafx.collections.ObservableList;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface InstructorService {
    ObservableList<Instructor> getInstructores();
    void guardar(Instructor instructor);
    ObservableList<DetalleLiquidacion> getLiquidacion(String instructorNombre, String mes);
    void aplicarDescuento(DetalleLiquidacion item);
    void registrarPagoInstructor(String instructor, BigDecimal monto, LocalDate fecha, String metodo);
}
