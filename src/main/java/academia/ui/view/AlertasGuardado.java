package academia.ui.view;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Window;

final class AlertasGuardado {
    private AlertasGuardado() {}

    static void mostrar(Window ventana, String encabezado, RuntimeException fallo) {
        Throwable causa = fallo.getCause() != null ? fallo.getCause() : fallo;
        String mensaje = causa.getMessage();
        mostrar(ventana, encabezado, mensaje == null || mensaje.isBlank()
                ? "La operación no pudo completarse. Revisa los datos e inténtalo de nuevo." : mensaje);
    }

    static void mostrar(Window ventana, String encabezado, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.initOwner(ventana);
        alerta.setHeaderText(encabezado);
        Label detalle = new Label(mensaje);
        detalle.setWrapText(true);
        detalle.setPrefWidth(410);
        detalle.setMinHeight(Label.USE_PREF_SIZE);
        alerta.getDialogPane().setContent(detalle);
        alerta.setResizable(true);
        alerta.showAndWait();
    }
}
