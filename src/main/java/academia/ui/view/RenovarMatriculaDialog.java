package academia.ui.view;

import academia.ui.ResponsiveRow;
import academia.ui.UIComponents;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import java.time.LocalDate;

public final class RenovarMatriculaDialog {
    private RenovarMatriculaDialog() {}

    public static boolean mostrar(Window owner, String codigo) {
        DatosDemo datos = DatosDemo.getInstance();
        Matricula anterior = datos.matriculaActual(codigo);
        if (anterior == null) return false;
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.initOwner(owner);
        dialogo.setTitle("Renovar matrícula");
        dialogo.setHeaderText(anterior.alumnoNombre() + " · DNI " + anterior.alumnoDni());
        LocalDate proximoInicio = anterior.fechaFin().plusDays(1);
        if (proximoInicio.isBefore(LocalDate.now())) proximoInicio = LocalDate.now();
        DatePicker inicio = new DatePicker(proximoInicio);
        DatePicker fin = new DatePicker(proximoInicio.plusMonths(1));
        inicio.setMaxWidth(Double.MAX_VALUE);
        fin.setMaxWidth(Double.MAX_VALUE);
        Label error = new Label();
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: #dc2626;");
        Label plan = new Label("Plan " + anterior.planDetalle() + " · Importe " + UIComponents.formatMoney(anterior.precioTotal()));
        plan.setWrapText(true);
        Label indicacion = new Label("La renovación conserva al alumno y su historial. Puedes ajustar el plan y horario desde su ficha.");
        indicacion.setWrapText(true);
        VBox contenido = new VBox(14, plan, new ResponsiveRow(12, 180,
                new VBox(5, new Label("Inicio del nuevo periodo"), inicio),
                new VBox(5, new Label("Fin del nuevo periodo"), fin)), indicacion, error);
        contenido.setPadding(new Insets(16));
        contenido.setPrefWidth(470);
        dialogo.getDialogPane().setContent(contenido);
        ButtonType renovar = new ButtonType("Renovar matrícula", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, renovar);
        dialogo.getDialogPane().lookupButton(renovar).addEventFilter(javafx.event.ActionEvent.ACTION, evento -> {
            try {
                datos.renovarMatricula(codigo, inicio.getValue(), fin.getValue());
            } catch (RuntimeException fallo) {
                error.setText(fallo.getMessage());
                evento.consume();
            }
        });
        return dialogo.showAndWait().filter(renovar::equals).isPresent();
    }
}
