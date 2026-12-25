package academia.ui;

import javafx.scene.Node;
import javafx.scene.layout.*;

/** Apila tarjetas y paneles cuando el espacio disponible requiere menos columnas. */
public final class ResponsiveRow extends GridPane {
    private final double anchoMinimo;
    private int columnas = -1;
    private double primerAncho;
    private double ultimoAncho;

    public ResponsiveRow primerAncho(double ancho) {
        primerAncho = ancho;
        columnas = -1;
        distribuir(getWidth());
        return this;
    }

    public ResponsiveRow ultimoAncho(double ancho) {
        ultimoAncho = ancho;
        columnas = -1;
        distribuir(getWidth());
        return this;
    }

    public ResponsiveRow(double espacio, double anchoMinimo, Node... nodos) {
        this.anchoMinimo = anchoMinimo;
        setHgap(espacio);
        setVgap(espacio);
        setMinWidth(0);
        getChildren().addAll(nodos);
        for (Node n : nodos) {
            if (n instanceof Region r) { r.setMinWidth(0); r.setMaxWidth(Double.MAX_VALUE); }
        }
        widthProperty().addListener((obs, anterior, actual) -> distribuir(actual.doubleValue()));
        getChildren().addListener((javafx.collections.ListChangeListener<Node>) cambio -> {
            columnas = -1;
            distribuir(getWidth());
        });
        distribuir(0);
    }

    private void distribuir(double ancho) {
        int cantidad = Math.max(1, Math.min(getChildren().size(), (int) ((ancho + getHgap()) / (anchoMinimo + getHgap()))));
        if (cantidad == columnas) return;
        columnas = cantidad;
        getColumnConstraints().clear();
        for (int i = 0; i < columnas; i++) {
            ColumnConstraints columna = new ColumnConstraints();
            double fijo = i == 0 ? primerAncho : i == columnas - 1 ? ultimoAncho : 0;
            if (columnas > 1 && (primerAncho > 0 || ultimoAncho > 0)) {
                columna.setMinWidth(fijo);
                columna.setPrefWidth(fijo);
                columna.setMaxWidth(fijo > 0 ? fijo : Double.MAX_VALUE);
            } else columna.setPercentWidth(100.0 / columnas);
            columna.setHgrow(Priority.ALWAYS);
            getColumnConstraints().add(columna);
        }
        for (int i = 0; i < getChildren().size(); i++) {
            Node nodo = getChildren().get(i);
            setColumnIndex(nodo, i % columnas);
            setRowIndex(nodo, i / columnas);
            setHgrow(nodo, Priority.ALWAYS);
            setFillWidth(nodo, true);
            if (primerAncho > 0 || ultimoAncho > 0) {
                setFillHeight(nodo, false);
                setValignment(nodo, javafx.geometry.VPos.TOP);
            }
            if (nodo instanceof Region region) {
                region.setMinWidth(0);
                region.setMaxWidth(Double.MAX_VALUE);
            }
        }
    }
}
