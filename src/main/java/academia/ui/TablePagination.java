package academia.ui;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;

public final class TablePagination<T> extends FlowPane {
    private final TableView<T> tabla;
    private final ObservableList<T> origen;
    private final ComboBox<Integer> cantidad = new ComboBox<>(FXCollections.observableArrayList(10, 25, 50));
    private final Label informacion = new Label();
    private final Button anterior = new Button("Anterior");
    private final Button siguiente = new Button("Siguiente");
    private int pagina;

    public TablePagination(TableView<T> tabla, ObservableList<T> origen) {
        super(12, 12);
        this.tabla = tabla;
        this.origen = origen;
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("table-pagination-footer");
        cantidad.setValue(10);
        getChildren().addAll(new Label("Filas por página"), cantidad, informacion, anterior, siguiente);
        cantidad.setOnAction(e -> { pagina = 0; actualizar(); });
        anterior.setOnAction(e -> { pagina--; actualizar(); });
        siguiente.setOnAction(e -> { pagina++; actualizar(); });
        origen.addListener((ListChangeListener<T>) cambio -> { pagina = 0; actualizar(); });
        actualizar();
    }

    private void actualizar() {
        int inicio = pagina * cantidad.getValue();
        int fin = Math.min(origen.size(), inicio + cantidad.getValue());
        tabla.setItems(FXCollections.observableArrayList(origen.subList(inicio, fin)));
        informacion.setText((origen.isEmpty() ? 0 : inicio + 1) + "–" + fin + " de " + origen.size());
        anterior.setDisable(pagina == 0);
        siguiente.setDisable(fin >= origen.size());
    }
}
