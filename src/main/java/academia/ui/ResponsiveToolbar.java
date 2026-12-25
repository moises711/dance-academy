package academia.ui;

import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import java.util.List;

/** Mantiene la distribución de escritorio y envuelve los controles cuando falta ancho. */
public final class ResponsiveToolbar extends HBox {
    public ResponsiveToolbar(double espacio, Node... nodos) {
        super(espacio, nodos);
        setMinWidth(0);
        setMaxHeight(Region.USE_PREF_SIZE);
    }

    @Override public Orientation getContentBias() { return Orientation.HORIZONTAL; }

    private List<Node> controles() {
        return getManagedChildren().stream().filter(n -> n.getClass() != Region.class).toList();
    }

    private double anchoNecesario() {
        List<Node> controles = controles();
        return controles.stream().mapToDouble(n -> n.prefWidth(-1)).sum() + Math.max(0, controles.size() - 1) * getSpacing();
    }

    @Override protected double computeMinWidth(double altura) { return getInsets().getLeft() + getInsets().getRight(); }

    @Override protected double computeMinHeight(double ancho) { return computePrefHeight(ancho); }

    @Override protected double computePrefHeight(double ancho) {
        double disponible = ancho - getInsets().getLeft() - getInsets().getRight();
        if (disponible <= 0 || anchoNecesario() <= disponible) return super.computePrefHeight(ancho);
        return distribuir(disponible, false) + getInsets().getTop() + getInsets().getBottom();
    }

    @Override protected void layoutChildren() {
        double disponible = getWidth() - getInsets().getLeft() - getInsets().getRight();
        if (anchoNecesario() <= disponible) {
            super.layoutChildren();
            return;
        }
        for (Node nodo : getManagedChildren()) if (nodo.getClass() == Region.class) nodo.resizeRelocate(0, 0, 0, 0);
        distribuir(disponible, true);
    }

    private double distribuir(double disponible, boolean colocar) {
        double x = 0;
        double y = 0;
        double altoFila = 0;
        for (Node nodo : controles()) {
            double ancho = Math.min(disponible, nodo.prefWidth(-1));
            if (x > 0 && x + ancho > disponible) {
                x = 0;
                y += altoFila + getSpacing();
                altoFila = 0;
            }
            double alto = nodo.prefHeight(ancho);
            if (colocar) nodo.resizeRelocate(getInsets().getLeft() + x, getInsets().getTop() + y, ancho, alto);
            altoFila = Math.max(altoFila, alto);
            x += ancho + getSpacing();
        }
        return y + altoFila;
    }
}
