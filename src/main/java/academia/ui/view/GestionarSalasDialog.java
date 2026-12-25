package academia.ui.view;

import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.Sala;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import java.util.function.Consumer;

/** Gestión de salas con comprobación de horarios y confirmación de eliminación. */
public final class GestionarSalasDialog {
    private GestionarSalasDialog() {}

    public static void mostrar(Window owner, ObservableList<Sala> salas,
                               ObservableList<ClaseProgramada> clases, Consumer<Sala> onEliminar) {
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.initOwner(owner);
        dialogo.setTitle("Gestionar salas");
        dialogo.setHeaderText("Salas de la academia");
        ListView<Sala> lista = new ListView<>(salas);
        lista.setPrefHeight(240);
        lista.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(Sala sala, boolean empty) {
                super.updateItem(sala, empty);
                setText(empty || sala == null ? null : sala.etiqueta());
            }
        });
        lista.setPlaceholder(new Label("No hay salas registradas."));
        Label detalle = new Label("Selecciona una sala para revisar sus horarios.");
        detalle.setWrapText(true);
        Button eliminar = new Button("Eliminar sala");
        eliminar.setStyle("-fx-text-fill: #dc2626;");
        eliminar.setDisable(true);
        lista.getSelectionModel().selectedItemProperty().addListener((obs, anterior, sala) -> {
            if (sala == null) {
                eliminar.setDisable(true);
                detalle.setText("Selecciona una sala para revisar sus horarios.");
                return;
            }
            long horarios = clases.stream().filter(c -> c.sala().equalsIgnoreCase(sala.nombre())
                    || c.sala().equalsIgnoreCase(sala.etiqueta())).count();
            eliminar.setDisable(horarios > 0);
            detalle.setText(horarios > 0
                    ? sala.nombre() + ": " + horarios + " horario(s) asignado(s). Reasigna o elimina esos horarios antes de eliminar la sala."
                    : sala.nombre() + ": sin horarios asignados.");
        });
        eliminar.setOnAction(event -> {
            Sala sala = lista.getSelectionModel().getSelectedItem();
            if (sala == null) return;
            Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION);
            confirmar.initOwner(dialogo.getDialogPane().getScene().getWindow());
            confirmar.setTitle("Eliminar sala");
            confirmar.setHeaderText("¿Eliminar " + sala.nombre() + "?");
            confirmar.setContentText("La sala dejará de estar disponible para asignar horarios.");
            ButtonType aceptar = new ButtonType("Eliminar sala", ButtonBar.ButtonData.OK_DONE);
            confirmar.getButtonTypes().setAll(ButtonType.CANCEL, aceptar);
            if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != aceptar) return;
            try {
                onEliminar.accept(sala);
                lista.getSelectionModel().clearSelection();
                detalle.setText("Sala eliminada correctamente.");
            } catch (RuntimeException fallo) {
                detalle.setText("No se pudo eliminar la sala. " + fallo.getMessage());
            }
        });
        VBox contenido = new VBox(12, lista, detalle, eliminar);
        contenido.setPadding(new Insets(16));
        contenido.setPrefWidth(460);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.showAndWait();
    }
}
