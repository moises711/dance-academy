package academia.ui;

import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.layout.*;
import java.util.*;

public final class ResponsiveForms {
    private ResponsiveForms() {}

    private record Posicion(Node nodo, int columna, int fila, int ancho, int alto) {}

    /** Conserva el orden de cada par etiqueta/control cuando el formulario pasa a una columna. */
    public static void adaptar(GridPane grid, double limite, boolean etiquetasSeparadas) {
        List<Posicion> posiciones = grid.getChildren().stream().map(n -> new Posicion(n,
                valor(GridPane.getColumnIndex(n), 0), valor(GridPane.getRowIndex(n), 0),
                valor(GridPane.getColumnSpan(n), 1), valor(GridPane.getRowSpan(n), 1))).toList();
        List<ColumnConstraints> columnas = List.copyOf(grid.getColumnConstraints());
        int cantidad = posiciones.stream().mapToInt(p -> p.columna() + p.ancho()).max().orElse(1);
        grid.setMinWidth(0);
        for (Posicion p : posiciones) {
            GridPane.setHgrow(p.nodo(), Priority.ALWAYS);
            if (p.nodo() instanceof Control control) { control.setMinWidth(0); control.setMaxWidth(Double.MAX_VALUE); }
            else if (p.nodo() instanceof Region region) region.setMinWidth(0);
        }
        grid.widthProperty().addListener((obs, anterior, actual) -> {
            boolean compacto = actual.doubleValue() < limite;
            grid.getColumnConstraints().clear();
            if (!compacto) grid.getColumnConstraints().addAll(columnas);
            for (Posicion p : posiciones) {
                int fila = etiquetasSeparadas ? (p.fila() / 2 * cantidad + p.columna()) * 2 + p.fila() % 2 : p.fila() * cantidad + p.columna();
                GridPane.setConstraints(p.nodo(), compacto ? 0 : p.columna(), compacto ? fila : p.fila(), compacto ? 1 : p.ancho(), p.alto());
            }
        });
    }

    private static int valor(Integer valor, int defecto) { return valor == null ? defecto : valor; }
}
