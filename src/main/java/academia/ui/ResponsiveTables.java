package academia.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;

public final class ResponsiveTables {
    private ResponsiveTables() {}

    public static void adaptar(Node nodo) {
        if (nodo instanceof TableView<?> tabla) {
            if (tabla.getProperties().putIfAbsent("responsive", true) != null) return;
            tabla.setMinWidth(0);
            if (tabla.getPlaceholder() == null) tabla.setPlaceholder(new Label("Sin registros"));
            double anchoMinimoTotal = 0;
            for (TableColumn<?, ?> columna : tabla.getColumns()) {
                double min = columna.getMinWidth() > 0 ? columna.getMinWidth() : Math.min(Math.max(60, columna.getPrefWidth() * 0.7), 100);
                columna.setMinWidth(min);
                anchoMinimoTotal += min;
            }
            final double limiteMinimo = anchoMinimoTotal;
            tabla.widthProperty().addListener((obs, anterior, actual) -> {
                double anchoActual = actual.doubleValue();
                if (anchoActual <= 0) return;
                tabla.setColumnResizePolicy(
                        anchoActual < limiteMinimo ? TableView.UNCONSTRAINED_RESIZE_POLICY : TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
                );
            });
            return;
        }
        if (nodo instanceof Parent padre) padre.getChildrenUnmodifiable().forEach(ResponsiveTables::adaptar);
    }
}
