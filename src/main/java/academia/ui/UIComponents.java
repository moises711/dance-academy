package academia.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class UIComponents {
    private static final DecimalFormat MONEY_FORMAT;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        MONEY_FORMAT = new DecimalFormat("S/ #,##0.00", symbols);
    }

    private UIComponents() {}

    public static Button botonAccion(String icono, String color, String descripcion) {
        Button boton = new Button("", Iconos.of(icono, 18, color));
        boton.getStyleClass().add("btn-icon");
        boton.setAccessibleText(descripcion);
        boton.setTooltip(new Tooltip(descripcion));
        return boton;
    }

    static Image imagenLogoNewDance() {
        var recurso = UIComponents.class.getResource("/academia/new-dance-logo.png");
        return new Image(recurso.toExternalForm());
    }

    public static ImageView logoNewDance(double ancho) {
        ImageView logo = new ImageView(imagenLogoNewDance());
        logo.setFitWidth(ancho);
        logo.setPreserveRatio(true);
        logo.setAccessibleText("New Dance");
        return logo;
    }

    public static java.util.List<String> periodosMensuales() {
        var formato = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE"));
        return java.util.stream.IntStream.range(0, 12)
                .mapToObj(i -> LocalDate.now().minusMonths(i).withDayOfMonth(1).format(formato)).toList();
    }

    public static String formatMoney(BigDecimal amount) {
        if (amount == null) return "S/ 0.00";
        return MONEY_FORMAT.format(amount);
    }

    public static String formatDate(LocalDate date) {
        if (date == null) return "--";
        return date.format(DATE_FORMAT);
    }

    public static VBox summaryCard(String iconName, String colorType, String labelText, String valueText) {
        var icon = Iconos.of(iconName, 24);
        var iconBox = new StackPane(icon);
        iconBox.getStyleClass().addAll("summary-icon-box", "summary-icon-" + colorType);

        var lbl = new Label(labelText.toUpperCase(Locale.ROOT));
        lbl.getStyleClass().add("summary-label");
        lbl.setWrapText(true);
        lbl.setMinWidth(0);

        var val = new Label(valueText);
        val.getStyleClass().add("summary-value");
        val.setMinWidth(0);
        val.setWrapText(true);

        var textCol = new VBox(2, lbl, val);
        textCol.setAlignment(Pos.CENTER_LEFT);
        textCol.setMinWidth(0);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        var row = new HBox(16, iconBox, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(0);

        var card = new VBox(row);
        card.getStyleClass().add("summary-card");
        card.setMinWidth(0);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    public static Label statusBadge(String status) {
        var badge = new Label(status);
        badge.getStyleClass().add("status-pill");
        String norm = status == null ? "" : status.toLowerCase(Locale.ROOT).trim();
        switch (norm) {
            case "pagado", "activo", "activa" -> badge.getStyleClass().add("status-pagado");
            case "pendiente", "por vencer" -> badge.getStyleClass().add("status-pendiente");
            case "vencido", "vencida", "inactivo" -> badge.getStyleClass().add("status-vencido");
            case "congelado", "congelada" -> badge.getStyleClass().add("status-congelado");
            default -> badge.getStyleClass().add("status-pendiente");
        }
        return badge;
    }

    public static Label disciplineChip(String discipline) {
        var chip = new Label(discipline);
        chip.getStyleClass().add("chip-disciplina");
        String norm = discipline == null ? "" : discipline.toLowerCase(Locale.ROOT);
        if (norm.contains("baile fit")) chip.getStyleClass().add("disciplina-baile-fit");
        else if (norm.contains("fit complex")) chip.getStyleClass().add("disciplina-fit-complex");
        else if (norm.contains("full body")) chip.getStyleClass().add("disciplina-full-body");
        else if (norm.contains("yoga")) chip.getStyleClass().add("disciplina-yoga");
        else if (norm.contains("danza")) chip.getStyleClass().add("disciplina-danza");
        else chip.getStyleClass().add("disciplina-baile-fit");
        return chip;
    }

    public static String getColorDisciplina(String discipline) {
        String norm = discipline == null ? "" : discipline.toLowerCase(Locale.ROOT);
        if (norm.contains("baile fit")) return "#ea580c";
        if (norm.contains("fit complex")) return "#7e22ce";
        if (norm.contains("full body")) return "#15803d";
        if (norm.contains("yoga")) return "#0f766e";
        if (norm.contains("danza")) return "#be185d";
        if (norm.contains("salsa")) return "#e11d48";
        if (norm.contains("bachata")) return "#9333ea";
        if (norm.contains("zumba")) return "#d97706";
        if (norm.contains("pilates")) return "#0284c7";
        return "#2563eb";
    }

    public static String getBgColorDisciplina(String discipline) {
        String norm = discipline == null ? "" : discipline.toLowerCase(Locale.ROOT);
        if (norm.contains("baile fit")) return "#ffedd5";
        if (norm.contains("fit complex")) return "#f3e8ff";
        if (norm.contains("full body")) return "#dcfce7";
        if (norm.contains("yoga")) return "#ccfbf1";
        if (norm.contains("danza")) return "#fce7f3";
        if (norm.contains("salsa")) return "#ffe4e6";
        if (norm.contains("bachata")) return "#f3e8ff";
        if (norm.contains("zumba")) return "#fef3c7";
        if (norm.contains("pilates")) return "#e0f2fe";
        return "#eff6ff";
    }

    public static Label crearBadgeEstado(String status) {
        return statusBadge(status);
    }

    public static Label crearChipDisciplina(String discipline) {
        return disciplineChip(discipline);
    }

    public static Region spacer() {
        var r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
