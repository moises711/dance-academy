package academia.ui.view;

import academia.ui.model.Models.Sala;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import java.util.Optional;

public final class NuevaSalaDialog {
    private NuevaSalaDialog() {}

    public static Optional<Sala> mostrar(Window owner) {
        Dialog<Sala> dialogo = new Dialog<>();
        dialogo.initOwner(owner);
        dialogo.setTitle("Nueva sala");
        dialogo.setResultConverter(tipo -> null);
        dialogo.setHeaderText("Crear sala");
        TextField nombre = new TextField();
        nombre.setPromptText("Ej. Sala D");
        TextField descripcion = new TextField();
        descripcion.setPromptText("Ej. Danza · opcional");
        Label error = new Label();
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: #dc2626;");
        VBox campos = new VBox(10, new Label("Nombre de la sala *"), nombre, new Label("Descripción"), descripcion, error);
        campos.setPadding(new Insets(16));
        campos.setPrefWidth(360);
        dialogo.getDialogPane().setContent(campos);
        ButtonType guardar = new ButtonType("Crear sala", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, guardar);
        dialogo.getDialogPane().lookupButton(guardar).addEventFilter(javafx.event.ActionEvent.ACTION, evento -> {
            evento.consume();
            try {
                Sala sala = DatosDemo.getInstance().crearSala(nombre.getText(), descripcion.getText());
                dialogo.setResult(sala);
                dialogo.close();
            } catch (RuntimeException fallo) {
                error.setText(fallo.getMessage());
            }
        });
        return dialogo.showAndWait();
    }
}
